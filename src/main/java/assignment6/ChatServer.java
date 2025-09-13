package assignment6;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The server class that opens a new server socket and runs the server on it.
 */
public class ChatServer {

  private final List<ClientHandler> clientHandlerList;
  private final ServerSocket serverSocket;
  /**
   * A shared boolean indicating if the server is running.
   */
  public AtomicBoolean isRunning;

  /**
   * A constant int representing the maximum clients that can be connected to the server.
   */
  private static final int MAX_CLIENTS = 10;
  /**
   * A constant string representing the delimiter after the client's names, will follow by message.
   */
  private static final String SPEAKING_DELIMITER = ": ";
  /**
   * A constant string representing the delimiter between sender and receiver's names.
   */
  private static final String SENDER_TO_RECEIVER = " -> ";
  /**
   * A constant representing the args length for main.
   */
  private static final int MAIN_ARG_LENGTH = 1;
  /**
   * A constant representing the port index.
   */
  private static final int PORT_NUMBER_INDEX = 0;

  /**
   * Constructs a new ChatServer object, and add a shutdown hook to close the server when JVM closes.
   * @param port the port number
   */
  public ChatServer(int port) {
    this.clientHandlerList = Collections.synchronizedList(new ArrayList<>());
    isRunning = new AtomicBoolean();
    try {
      this.serverSocket = new ServerSocket(port);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
    Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));
  }

  /**
   * The method that starts the server by opening the server socket and allows clients to connect to
   * the server as the number of clients does not exceed the limit.
   */
  public void startServer() {
    System.out.println("Server started and listening on port " + serverSocket.getLocalPort());
    // A boolean representing the server is running.
    this.isRunning.set(true);
    while (isRunning.get()) {
      try {
        Socket clientSocket = serverSocket.accept();
        ClientHandler clientHandler = new ClientHandler(clientSocket, this);
        new Thread(clientHandler).start();
      } catch (IOException e) {
        // If the server is closed, break from the loop.
        if (!isRunning.get() && this.serverSocket.isClosed()) {
          break;
        }
        System.err.println("IOException when starting the server: " + e.getMessage());
      }
    }

  }

  /**
   * The method that sends the broadcastMessage to all connected clients.
   * @param senderName the sender client's name
   * @param message the message to broadcast
   * @return true if send successfully and false if sender is not in client list
   */
  public synchronized boolean broadcastMessage(String senderName, String message) {
    // Client not connected to the server.
    if (!nameIsInClientList(senderName)) {
      return false;
    }
    String messageWithSenderName = senderName + SPEAKING_DELIMITER + message;
    for (ClientHandler clientHandler: this.clientHandlerList) {
      clientHandler.sendBroadcastMessage(senderName, messageWithSenderName);
    }
    return true;
  }

  /**
   * The method that sends the directMessage to receiver.
   * @param senderName the sender client's name
   * @param receiverName the receiver client's name
   * @param message the message to send to the receiver
   * @param isInsult boolean representing if this is an insult message
   * @return true if send successfully and false if sender or receiver is not in client list
   */
  public synchronized boolean directMessage(String senderName, String receiverName, String message, boolean isInsult) {
    if (!nameIsInClientList(senderName)) {
      return false;
    }

    // Check if receiver is in client list.
    ClientHandler receiver = null;
    for (ClientHandler clientHandler: this.clientHandlerList) {
      if (clientHandler.getClientName().equals(receiverName)) {
        receiver = clientHandler;
      }
    }
    if (receiver == null) {
      return false;
    }

    String messageWithName = senderName + SENDER_TO_RECEIVER + receiverName
        + SPEAKING_DELIMITER + message;
    receiver.sendDirectMessage(senderName, receiverName, messageWithName, isInsult);
    return true;
  }

  /**
   * The method that removes the given client from the client list.
   * @param client the client to remove
   * @return true if remove successfully and false if client not found in list
   */
  public synchronized boolean removeClient(ClientHandler client) {
    for (ClientHandler clientHandler: this.clientHandlerList) {
      // Client found
      if (clientHandler.getClientName().equals(client.getClientName())) {
        this.clientHandlerList.remove(client);
        return true;
      }
    }
    return false;
  }

  /**
   * The method that adds a new client to the client list.
   * @param client the client to add
   * @return the ConnectResult (ALREADY_CONNECTED, SUCCESS, SERVER_FULL)
   */
  public synchronized ConnectResult addClient(ClientHandler client) {
    if (this.clientHandlerList.size() < MAX_CLIENTS) {
      for (ClientHandler clientHandler: this.clientHandlerList) {
        // If client is already connected.
        if (clientHandler.equals(client)) {
          return ConnectResult.ALREADY_CONNECTED;
        }
      }
      this.clientHandlerList.add(client);
      return ConnectResult.SUCCESS;
    }
    return ConnectResult.SERVER_FULL;
  }

  /**
   * A getter method that gets the local client list.
   * @return the local client handler list
   */
  public synchronized List<ClientHandler> getClientHandlerList() {
    return this.clientHandlerList;
  }

  /**
   * The method that handles the server shutdown.
   */
  public synchronized void shutdown() {
    if (isRunning.get()) {
      System.out.println("Server is shutting down...");
    }
    this.isRunning.set(false);
    if (!this.serverSocket.isClosed()) {
      try {
        List<ClientHandler> copyList = new ArrayList<>(this.clientHandlerList);
        for (ClientHandler clientHandler: copyList) {
          clientHandler.close();
        }

        serverSocket.close();
        System.out.println("Server shutdown complete.");
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    }

  }

  /**
   * A helper method that checks if the name of the client matches a name in the client list.
   * @param name the name to check
   * @return true if matches and false otherwise
   */
  private boolean nameIsInClientList(String name) {
    for (ClientHandler clientHandler: this.clientHandlerList) {
      if (clientHandler.getClientName().equals(name)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Overridden equal method that compares the values of the object.
   * @param o the object to compare with
   * @return true if equals and false otherwise
   */
  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ChatServer that = (ChatServer) o;
    return serverSocket.equals(that.serverSocket);
  }

  /**
   * Overridden hashcode method that generates hashcode from local variables.
   * @return the hashcode of the object
   */
  @Override
  public int hashCode() {
    return Objects.hash(serverSocket);
  }

  /**
   * The main method that runs the server.
   * @param args the input arguments
   */
  public static void main(String[] args) {
    if (args.length != MAIN_ARG_LENGTH) {
      System.out.println("Please provide the <port number>.");
    }
    ChatServer server = new ChatServer(Integer.parseInt(args[PORT_NUMBER_INDEX]));
    server.startServer();
  }
}
