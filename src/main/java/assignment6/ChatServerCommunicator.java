package assignment6;


import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The ChatServerCommunicator class that send messages to server and receive server messages.
 */
public class ChatServerCommunicator implements Runnable {

  private final Socket socket;
  private final DataInputStream inputStream;
  private final DataOutputStream outputStream;
  private final BlockingQueue<String[]> inputMessageQueue;
  private final BlockingQueue<String> outputMessageQueue;
  private final ChatClientInterface clientInterface;
  /**
   * A shared boolean indicating if the communicator is running.
   */
  public AtomicBoolean isRunning;
  /**
   * A shared boolean indicating if the communicator is connected to server.
   */
  public AtomicBoolean isConnected;
  /**
   * A constant representing the delimiter.
   */
  private static final char DELIMITER = ' ';
  /**
   * A constant representing the delimiter when writing query respond.
   */
  private static final String QUERY_PRINTING_DELIMITER = ". ";
  /**
   * A constant representing the unrecognized protocol error.
   */
  private static final String UNRECOGNIZED_PROTOCOL = "unrecognized protocol";
  /**
   * A constant representing the unrecognized no delimiter error.
   */
  private static final String NO_DELIMITER = "no delimiter";
  /**
   * A constant representing the unrecognized unhandled protocol error.
   */
  private static final String UNHANDLED_PROTOCOL = "client do not handle";
  /**
   * A constant representing the unrecognized missing connect response error.
   */
  private static final String MISSING_CONNECT_RESPONSE = "missing connect response";
  /**
   * A constant representing the sleeping time.
   */
  private static final int SLEEP_TIME = 100;

  /**
   * Constructs a new ChatServerCommunicator object.
   * @param address the ip address of server
   * @param port the port of server
   * @param clientInterface the clientInterface that's running this thread
   * @param outputMessageQueue the queue to put message for interface to print
   * @throws IOException IO exception
   */
  public ChatServerCommunicator(String address, int port, ChatClientInterface clientInterface, BlockingQueue<String> outputMessageQueue) throws IOException {
    this.socket = new Socket(address, port);
    this.outputStream = new DataOutputStream(socket.getOutputStream());
    this.inputStream = new DataInputStream(socket.getInputStream());
    this.inputMessageQueue = new LinkedBlockingQueue<>();
    this.outputMessageQueue = outputMessageQueue;
    this.clientInterface = clientInterface;
    this.isRunning = new AtomicBoolean();
    this.isConnected = new AtomicBoolean();
  }

  /**
   * The main method that first tries to connect to server, and then handle sending and receiving
   * messages to and from server.
   */
  @Override
  public void run() {
    this.isRunning.set(true);
    try {
      // handshake before doing anything else.
      sendConnectMessage();
      while (!this.socket.isClosed() && this.inputStream.available() <= 0) {
        // Wait for response.
        Thread.sleep(SLEEP_TIME);
      }
      ChatroomProtocol chatroomProtocol = getAndValidateProtocol();
      if (chatroomProtocol != ChatroomProtocol.CONNECT_RESPONSE) {
        throw new InvalidProtocolException(MISSING_CONNECT_RESPONSE);
      }
      checkDelimiter();
      handleConnectResponse();

      while (!this.socket.isClosed() && this.isConnected.get()) {
        if (!this.inputMessageQueue.isEmpty()) {
          takeCommandAndSendToServer();
        }

        if (this.inputStream.available() > 0) {
          chatroomProtocol = getAndValidateProtocol();
          checkDelimiter();
          decodeAndHandleMessage(chatroomProtocol);
        }
        else {
          // Wait for response.
          Thread.sleep(SLEEP_TIME);
        }
      }
      close();
    } catch (IOException | InterruptedException e) {
      throw new RuntimeException(e);
    } catch (MissingDelimiterException | InvalidProtocolException e) {
      sendFailMessage(e.getMessage());
      close();
    }
  }

  /**
   * A helper method that take the user command and send message server.
   * @throws InterruptedException Interrupted exception
   */
  private void takeCommandAndSendToServer() throws InterruptedException {
    String[] userInput = this.inputMessageQueue.take();
    String command = userInput[ChatClientInterface.COMMAND_INDEX];
    String firstArg = userInput.length > ChatClientInterface.FIRST_ARG_INDEX ? userInput[ChatClientInterface.FIRST_ARG_INDEX] : "";
    switch (command) {
      case ChatClientInterface.LOGOFF_COMMAND:
        sendDisconnectMessage();
        break;
      case ChatClientInterface.QUERY_COMMAND:
        sendQueryUsers();
        break;
      case ChatClientInterface.BROADCAST_COMMAND:
        sendBroadcastMessage(firstArg);
        break;
      default:
        if (command.startsWith(ChatClientInterface.DIRECT_COMMAND)) {
          sendDirectMessage(command.substring(1), firstArg);
        }
        else if (command.startsWith(ChatClientInterface.INSULT_COMMAND)) {
          sendInsult(command.substring(1));
        }
    }
  }

  /**
   * A helper method that decodes the message received from the server and handles it.
   * @param chatroomProtocol the protocol received
   * @throws IOException IO exception
   */
  private void decodeAndHandleMessage(ChatroomProtocol chatroomProtocol) throws IOException {
    switch (chatroomProtocol) {
      case CONNECT_MESSAGE:
      case QUERY_CONNECTED_USERS:
      case DISCONNECT_MESSAGE:
        // Should not receive this message.
        throw new InvalidProtocolException(UNHANDLED_PROTOCOL);
      case CONNECT_RESPONSE:
        // To-do
        // Check if it's disconnect response. Could add a boolean indicating whether the user says log off or not.
        handleConnectResponse();
        break;
      case QUERY_USER_RESPONSE:
        // send result to client.
        handleQueryRespond();
        break;
      case BROADCAST_MESSAGE:
        // send result to client.
        handleBroadcastMessage();
        break;
      case DIRECT_MESSAGE:
      case SEND_INSULT:
        // send result to client.
        handleDirectMessage();
        break;
      case FAILED_MESSAGE:
        // Inform client.
        handleFailedMessage();
        break;
      default:
        throw new InvalidProtocolException(UNRECOGNIZED_PROTOCOL);
    }
  }

  /**
   * A helper method that sends connect message.
   */
  private void sendConnectMessage() {
    try {
      this.outputStream.writeInt(ChatroomProtocol.CONNECT_MESSAGE.getValue());
      this.outputStream.writeByte(DELIMITER);
      writeUsername();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that sends disconnect message.
   */
  private void sendDisconnectMessage() {
    try {
      this.outputStream.writeInt(ChatroomProtocol.DISCONNECT_MESSAGE.getValue());
      this.outputStream.writeByte(DELIMITER);
      writeUsername();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that sends query users message.
   */
  private void sendQueryUsers() {
    try {
      this.outputStream.writeInt(ChatroomProtocol.QUERY_CONNECTED_USERS.getValue());
      this.outputStream.writeByte(DELIMITER);
      writeUsername();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that sends broadcast message.
   * @param message message to send
   */
  private void sendBroadcastMessage(String message) {
    try {
      this.outputStream.writeInt(ChatroomProtocol.BROADCAST_MESSAGE.getValue());
      this.outputStream.writeByte(DELIMITER);
      writeUsername();
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(message);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that sends direct message.
   * @param receiverName receiver's name
   * @param message message to send
   */
  private void sendDirectMessage(String receiverName, String message) {
    try {
      this.outputStream.writeInt(ChatroomProtocol.DIRECT_MESSAGE.getValue());
      this.outputStream.writeByte(DELIMITER);
      writeUsername();
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(receiverName);
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(message);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that sends direct message.
   * @param receiverName receiver's name
   */
  private void sendInsult(String receiverName) {
    try {
      this.outputStream.writeInt(ChatroomProtocol.SEND_INSULT.getValue());
      this.outputStream.writeByte(DELIMITER);
      writeUsername();
      this.outputStream.writeByte(DELIMITER);
      writeMessageWithSize(receiverName);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that handles connect response.
   * @throws IOException IO exception
   */
  private void handleConnectResponse() throws IOException {
    boolean success = this.inputStream.readBoolean();
    checkDelimiter();
    String connectResponseMessage = readReceivedMessage();

    // Send message to client.
    try {
      this.outputMessageQueue.put(connectResponseMessage);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }

    if (success) {
      if (connectResponseMessage.equals("You are no longer connected.")) {
        this.isConnected.set(false);
      }
      else if (!this.isConnected.get()) {
        this.isConnected.set(true);
      }
      // If receive connect response multiple times.
      else {
        throw new InvalidProtocolException(UNHANDLED_PROTOCOL);
      }
    }

    // Close client socket if connection failed.
    if (!success && !this.isConnected.get()) {
      close();
    }
  }

  /**
   * A helper method that handles query response.
   */
  private void handleQueryRespond() {
    try {
      int numOfUsers = this.inputStream.readInt();
      StringBuilder queryResponse = new StringBuilder();
      for (int i = 0; i < numOfUsers; i++) {
        checkDelimiter();
        String message = readReceivedMessage();
        queryResponse.append(i).append(QUERY_PRINTING_DELIMITER).append(message).append("\n");
      }
      this.outputMessageQueue.put(queryResponse.toString());
    } catch (IOException | InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that handles broadcast response.
   */
  private void handleBroadcastMessage() {
    // Sender name.
    readReceivedMessage();
    checkDelimiter();
    String broadcastMessage = readReceivedMessage();
    try {
      this.outputMessageQueue.put(broadcastMessage);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that handles direct response.
   */
  private void handleDirectMessage() {
    // Sender name.
    readReceivedMessage();
    checkDelimiter();
    // Receiver name.
    readReceivedMessage();
    checkDelimiter();

    String directMessage = readReceivedMessage();
    try {
      this.outputMessageQueue.put(directMessage);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that handles failed response.
   */
  private void handleFailedMessage() {
    String failedReason = readReceivedMessage();
    try {
      this.outputMessageQueue.put(failedReason);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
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
   * A helper method that gets and validates protocol
   * @return the protocol read or null
   * @throws IOException IO exception
   */
  private ChatroomProtocol getAndValidateProtocol() throws IOException {
    int protocol = this.inputStream.readInt();
    ChatroomProtocol chatroomProtocol = ChatroomProtocol.fromInt(protocol);
    if (chatroomProtocol == null) {
      throw new InvalidProtocolException(UNRECOGNIZED_PROTOCOL);
    }
    return chatroomProtocol;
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
   * A method that writes the username.
   * @throws IOException IO exception
   */
  private void writeUsername() throws IOException {
    String username = this.clientInterface.getUsername();
    writeMessageWithSize(username);
  }

  /**
   * A method that sends back the fail message.
   * @param failedReason the failed reason
   */
  private void sendFailMessage(String failedReason) {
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
        case UNHANDLED_PROTOCOL:
          message = "Protocol recognized but should not be handled by the client.";
          break;
        case MISSING_CONNECT_RESPONSE:
          message = "Connect response is missing.";
          break;
        default:
          message = "Unknown error.";
      }
      this.outputMessageQueue.put(message);
      writeMessageWithSize(message);
    } catch (IOException | InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A method that takes user input.
   * @param userInput a list of string representing user input
   */
  public void takeUserInput(String[] userInput) {
    try {
      this.inputMessageQueue.put(userInput);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A method that closes the communicator.
   */
  public void close() {
    try {
      if (!this.socket.isClosed()) {
        this.outputMessageQueue.put("Closing client socket...");
      }
      if (this.outputStream != null) {
        this.outputStream.close();
      }
      if (this.inputStream != null) {
        this.inputStream.close();
      }
      if (this.socket != null) {
        this.socket.close();
      }
      this.isRunning.set(false);
    } catch (IOException | InterruptedException e) {
      throw new RuntimeException(e);
    }
  }
}
