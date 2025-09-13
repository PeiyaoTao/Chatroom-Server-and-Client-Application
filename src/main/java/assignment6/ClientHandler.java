package assignment6;

import assignment4.Grammar;
import assignment4.JsonReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The ClientHandler class that handles client sockets.
 */
public class ClientHandler implements Runnable {

  private final Socket clientSocket;
  private final ChatServer chatServer;
  private DataOutputStream outputStream;
  private DataInputStream inputStream;
  private String clientName;
  private final Grammar grammar;

  /**
   * A constant representing connect response to send.
   */
  private static final boolean CONNECT = false;
  /**
   * A constant representing disconnect response to send.
   */
  private static final boolean DISCONNECT = true;
  /**
   * A constant representing query failed signal to write.
   */
  private static final int QUERY_REQUEST_FAIL_SIGNAL = 0;
  /**
   * A constant representing delimiter.
   */
  private static final char DELIMITER = ' ';
  /**
   * A constant representing the unrecognized no delimiter error.
   */
  private static final String NO_DELIMITER = "no delimiter";
  /**
   * A constant representing the unrecognized protocol error.
   */
  private static final String UNRECOGNIZED_PROTOCOL = "unrecognized protocol received";
  /**
   * A constant representing the not connected error.
   */
  private static final String NOT_CONNECTED = "not connected to server";
  /**
   * A constant representing the unhandled protocol error.
   */
  private static final String UNHANDLED_PROTOCOL = "server do not handle";
  /**
   * A constant representing the invalid name error.
   */
  private static final String INVALID_NAME = "invalid name";
  /**
   * A constant representing the file path of the compliment grammar.
   */
  private static final String COMPLIMENT_GRAMMAR_FILE_PATH = "compliment_grammar.json";
  /**
   * A constant representing the direct message.
   */
  private static final boolean DIRECT = false;
  /**
   * A constant representing the insult message.
   */
  private static final boolean INSULT = true;

  /**
   * Constructs a new ClientHandler object.
   * @param socket the client socket
   * @param chatServer the server
   */
  public ClientHandler(Socket socket, ChatServer chatServer) {
    this.clientSocket = socket;
    this.chatServer = chatServer;
    JsonReader jsonReader = new JsonReader(COMPLIMENT_GRAMMAR_FILE_PATH);
    this.grammar = new Grammar(jsonReader.readToMap());
  }

  /**
   * The main method of the thread that handles sending and receiving from client.
   */
  @Override
  public void run() {
    try {
      this.outputStream = new DataOutputStream(this.clientSocket.getOutputStream());
      this.inputStream = new DataInputStream(this.clientSocket.getInputStream());

      boolean handshakeComplete = false;

      while (!this.clientSocket.isClosed() && chatServer.isRunning.get()) {
        int protocol = this.inputStream.readInt();
        ChatroomProtocol chatroomProtocol = ChatroomProtocol.fromInt(protocol);
        try {
          validateProtocol(chatroomProtocol);
          if (!handshakeComplete) {
            // Check if first handshake is connect-message.
            validateHandshake(chatroomProtocol);
            checkDelimiter();
            handleConnectMessage(CONNECT);
            handshakeComplete = true;
          }
          else {
            checkDelimiter();
            decodeAndHandleMessage(chatroomProtocol);
          }

        } catch (MissingDelimiterException | InvalidProtocolException e) {
          sendFailedMessage(e.getMessage());
          close();
        }
      }
      close();
    } catch (IOException e) {
      close();
    }
  }

  /**
   * A method that writes broadcast message.
   * @param senderName sender's name
   * @param message message to send
   */
  public void sendBroadcastMessage(String senderName, String message) {
    try {
      this.outputStream.writeInt(ChatroomProtocol.BROADCAST_MESSAGE.getValue());
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(senderName);
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(message);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A method that writes direct message.
   * @param senderName sender's name
   * @param receiverName receiver's name
   * @param message message to send
   * @param isInsult if the message is insult message
   */
  public void sendDirectMessage(String senderName, String receiverName, String message, boolean isInsult) {
    try {
      if (isInsult) {
        this.outputStream.writeInt(ChatroomProtocol.SEND_INSULT.getValue());
      }
      else {
        this.outputStream.writeInt(ChatroomProtocol.DIRECT_MESSAGE.getValue());
      }
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(senderName);
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(receiverName);
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(message);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that decodes the message received from the server and handles it.
   * @param chatroomProtocol the protocol received
   */
  private void decodeAndHandleMessage(ChatroomProtocol chatroomProtocol) {
    switch (chatroomProtocol) {
      case CONNECT_MESSAGE:
        // Should send already connected response.
        handleConnectMessage(CONNECT);
        break;
      case CONNECT_RESPONSE:
        sendFailedMessage(UNHANDLED_PROTOCOL);
        skipRestOfConnectResponse();
        break;
      case DISCONNECT_MESSAGE:
        handleConnectMessage(DISCONNECT);
        break;
      case QUERY_CONNECTED_USERS:
        handleQueryUsers();
        break;
      case QUERY_USER_RESPONSE:
        // Should never receive this protocol.
        // Send back failed message.
        sendFailedMessage(UNHANDLED_PROTOCOL);
        skipRestOfQueryResponse();
        break;
      case BROADCAST_MESSAGE:
        handleBroadcastMessage();
        break;
      case DIRECT_MESSAGE:
        handleDirectMessage();
        break;
      case FAILED_MESSAGE:
        // Skip failed message.
        sendFailedMessage(UNHANDLED_PROTOCOL);
        skipRestOfFailedMessage();
        break;
      case SEND_INSULT:
        // Send compliment instead.
        handleSendCompliment();
        break;
      default:
        sendFailedMessage(UNRECOGNIZED_PROTOCOL);
        close();
    }
  }

  /**
   * A helper method that handles CONNECT_MESSAGE and DISCONNECT_MESSAGE, and send back response.
   * @param isDisconnect a boolean representing if it's a disconnect message
   */
  private void handleConnectMessage(Boolean isDisconnect) {
    // Decode message.
    this.clientName = readReceivedMessage();
    // Send back response.
    sendConnectResponse(isDisconnect);
  }

  /**
   * A helper method that sends back connect or disconnect response.
   * @param isDisconnect a boolean representing if it's a disconnect message
   */
  private void sendConnectResponse(Boolean isDisconnect) {
    boolean success = false;
    String message;
    boolean needToCloseSocket = false;

    if (isDisconnect) {
      needToCloseSocket = true;
      if (this.chatServer.removeClient(this)) {
        success = true;
        message = "You are no longer connected.";
      }
      else {
        message = "You were not connected.";
      }
    }
    else {
      // Handle various situations when connecting to server.
      switch (this.chatServer.addClient(this)) {
        case SUCCESS:
          success = true;
          int numberOfOtherConnectedClients = this.chatServer.getClientHandlerList().size() - 1;
          message = "There are " + numberOfOtherConnectedClients + " other connected clients.";
          break;
        case SERVER_FULL:
          needToCloseSocket = true;
          message = "The server reaches maximum capacity. Please try again later.";
          break;
        case ALREADY_CONNECTED:
          message = "Already connected to the server.";
          break;
        default:
          needToCloseSocket = true;
          message = "Unknown error occurred when connecting to server.";
      }
    }
    try {
      this.outputStream.writeInt(ChatroomProtocol.CONNECT_RESPONSE.getValue());
      this.outputStream.writeByte(DELIMITER);
      this.outputStream.writeBoolean(success);
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(message);
      this.outputStream.flush();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }

    if (needToCloseSocket) {
      close();
    }
  }

  /**
   * A helper method that handles query users message
   */
  private void handleQueryUsers() {
    String name = readReceivedMessage();
    sendQueryResponse(name);
  }

  /**
   * A helper method that sends back the query response. It checks if the client requesting is
   * connected to the server before sending the response.
   * @param name the requesting client's name
   */
  private void sendQueryResponse(String name) {
    List<ClientHandler> clientList = this.chatServer.getClientHandlerList();

    // boolean that checks if the client list contains the request client.
    boolean containsRequestClient = false;
    List<String> otherClientNameList = new ArrayList<>();
    for (ClientHandler client: clientList) {
      String currClientName = client.getClientName();
      if (currClientName.equals(name)) {
        containsRequestClient = true;
      }
      else {
        otherClientNameList.add(currClientName);
      }
    }

    // Outputting.
    try {
      this.outputStream.writeInt(ChatroomProtocol.QUERY_USER_RESPONSE.getValue());
      this.outputStream.writeByte(DELIMITER);
      // If the requesting client is not in the connected list.
      if (!containsRequestClient) {
        this.outputStream.writeInt(QUERY_REQUEST_FAIL_SIGNAL);
      }
      else {
        this.outputStream.writeInt(otherClientNameList.size()); // Could also be 0 if list is empty.
        for (String currName: otherClientNameList) {
          // Write a delimiter before writing message, also prevents writing a delimiter after all
          // messages are done writing.
          this.outputStream.writeByte(DELIMITER);
          writeMessageWithSize(currName);
        }
      }
      this.outputStream.flush();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that handles broadcast response.
   */
  private void handleBroadcastMessage() {
    String name = readReceivedMessage();
    if (isValidSenderName(name)) {
      checkDelimiter();
      String message = readReceivedMessage();
      boolean success = this.chatServer.broadcastMessage(name, message);
      if (!success) {
        sendFailedMessage(INVALID_NAME);
      }
    }
  }

  /**
   * A helper method that handles direct response.
   */
  private void handleDirectMessage() {
    String senderName = readReceivedMessage();
    if (isValidSenderName(senderName)) {
      checkDelimiter();
      String receiverName = readReceivedMessage();
      checkDelimiter();
      String message = readReceivedMessage();
      boolean success = this.chatServer.directMessage(senderName, receiverName, message, DIRECT);
      if (!success) {
        sendFailedMessage(INVALID_NAME);
      }
    }
  }

  /**
   * A method that handles send insult.
   */
  private void handleSendCompliment() {
    String senderName = readReceivedMessage();
    if (isValidSenderName(senderName)) {
      checkDelimiter();
      String receiverName = readReceivedMessage();

      // Generate new compliment message.

      String message = this.grammar.expandGrammar();
      boolean success = this.chatServer.directMessage(senderName, receiverName, message, INSULT);
      if (!success) {
        sendFailedMessage(INVALID_NAME);
      }
    }
  }

  /**
   * A helper method that reads received message to a string.
   * @return the string containing the received message
   */
  private String readReceivedMessage() {
    try {
      int length = this.inputStream.readInt();
      byte[] messageByteArray = new byte[length];
      checkDelimiter();
      this.inputStream.readFully(messageByteArray);
      return new String(messageByteArray, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that checks delimiter of received message.
   */
  private void checkDelimiter() {
    try {
      byte space = this.inputStream.readByte();
      if (space != DELIMITER) {
        throw new MissingDelimiterException(NO_DELIMITER);
      }
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A method that validates the received protocol.
   * @param chatroomProtocol the protocol to check
   */
  private void validateProtocol(ChatroomProtocol chatroomProtocol) {
    if (chatroomProtocol == null) {
      throw new InvalidProtocolException(UNRECOGNIZED_PROTOCOL);
    }
  }

  /**
   * A method that checks if first request in handshake.
   * @param chatroomProtocol the protocol to check
   */
  private void validateHandshake(ChatroomProtocol chatroomProtocol) {
    if (chatroomProtocol != ChatroomProtocol.CONNECT_MESSAGE) {
      throw new InvalidProtocolException(NOT_CONNECTED);
    }
  }

  /**
   * A method that sends back the fail message.
   * @param failedReason the failed reason
   */
  private void sendFailedMessage(String failedReason) {
    try {
      this.outputStream.writeInt(ChatroomProtocol.FAILED_MESSAGE.getValue());
      this.outputStream.writeByte(DELIMITER);
      String message;
      switch (failedReason) {
        case NO_DELIMITER:
          message = "Received message of wrong format. Missing delimiter.";
          break;
        case UNRECOGNIZED_PROTOCOL:
          message = "Unrecognized protocol received. Unable to process request.";
          break;
        case NOT_CONNECTED:
          message = "Client is not connected to server.";
          break;
        case UNHANDLED_PROTOCOL:
          message = "Protocol recognized but should not be handled by the server.";
          break;
        case INVALID_NAME:
          message = "Invalid name. Failed to send message.";
          break;
        default:
          message = "Unknown error.";
      }
      writeMessageWithSize(message);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A method that validates the sender name.
   * @param name name to validate
   * @return true if valid and false otherwise
   */
  private boolean isValidSenderName(String name) {
    if (!name.equals(this.clientName)) {
      sendFailedMessage(INVALID_NAME);
      return false;
    }
    return true;
  }

  /**
   * A helper method that writes message with size to output stream
   * @param message message to write
   * @throws IOException IO exception
   */
  private void writeMessageWithSize(String message) throws IOException {
    byte[] messageByteArray = message.getBytes(StandardCharsets.UTF_8);
    this.outputStream.writeInt(messageByteArray.length);
    this.outputStream.writeByte(DELIMITER);
    this.outputStream.write(messageByteArray);
  }

  /**
   * A method that skips connect response message.
   */
  private void skipRestOfConnectResponse() {
    try {
      this.inputStream.readBoolean();
      checkDelimiter();
      int length = this.inputStream.readInt();
      checkDelimiter();
      this.inputStream.skipBytes(length);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A method that skips query response message.
   */
  private void skipRestOfQueryResponse() {
    try {
      int numberOfClients = this.inputStream.readInt();
      for (int i = 0; i < numberOfClients; i++) {
        checkDelimiter();
        int length = this.inputStream.readInt();
        checkDelimiter();
        this.inputStream.skipBytes(length);
      }
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A method that skips failed message.
   */
  private void skipRestOfFailedMessage() {
    try {
      int length = this.inputStream.readInt();
      checkDelimiter();
      this.inputStream.skipBytes(length);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A getter method that gets the client name.
   * @return the client name
   */
  public String getClientName() {
    return this.clientName;
  }

  /**
   * A method that closes the client handler.
   */
  public void close() {
    try {
      if (this.outputStream != null) {
        this.outputStream.close();
      }
      if (this.inputStream != null) {
        this.inputStream.close();
      }
      if (this.clientSocket != null) {
        this.clientSocket.close();
      }
      this.chatServer.removeClient(this);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * Overridden equal method that compares the values of the object.
   * @param o the object to compare with
   * @return true if equals and false otherwise
   */
  @Override
  public boolean equals(Object o) {
    return super.equals(o);
  }

  /**
   * Overridden hashcode method that generates hashcode from local variables.
   * @return the hashcode of the object
   */
  @Override
  public int hashCode() {
    return Objects.hash(clientSocket);
  }
}
