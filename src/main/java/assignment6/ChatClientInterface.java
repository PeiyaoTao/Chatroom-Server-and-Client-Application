package assignment6;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * The client interface class that interacts with the client.
 */
public class ChatClientInterface {

  private final String ip;
  private final int serverPort;
  private String username;
  private final BlockingQueue<String> outputMessageQueue;
  private ChatServerCommunicator chatServerCommunicator;
  /**
   * A constant representing the short sleep time.
   */
  private static final int SHORT_SLEEP_TIME = 100;
  /**
   * A constant representing the long sleep time.
   */
  private static final int LONG_SLEEP_TIME = 500;
  /**
   * A constant representing the input delimiter.
   */
  private static final String INPUT_DELIMITER = " ";
  /**
   * A constant representing the number of strings to split.
   */
  private static final int SPLIT_NUMBER = 2;
  /**
   * A constant representing the index of command.
   */
  public static final int COMMAND_INDEX = 0;
  /**
   * A constant representing the index of first arg.
   */
  public static final int FIRST_ARG_INDEX = 1;
  /**
   * A constant representing the length of the args of main.
   */
  private static final int MAIN_ARG_LENGTH = 2;
  /**
   * A constant representing the index of ip.
   */
  private static final int IP_INDEX = 0;
  /**
   * A constant representing the port index.
   */
  private static final int PORT_NUMBER_INDEX = 1;
  /**
   * A constant representing the list command.
   */
  public static final String LIST_COMMAND = "?";
  /**
   * A constant representing the logoff command.
   */
  public static final String LOGOFF_COMMAND = "logoff";
  /**
   * A constant representing the query command.
   */
  public static final String QUERY_COMMAND = "who";
  /**
   * A constant representing the broadcast command.
   */
  public static final String BROADCAST_COMMAND = "@all";
  /**
   * A constant representing the direct command.
   */
  public static final String DIRECT_COMMAND = "@";
  /**
   * A constant representing the insult command.
   */
  public static final String INSULT_COMMAND = "!";
  /**
   * A constant representing the exit.
   */
  public static final String EXIT_COMMAND = "exit";

  /**
   * Constructs a new ChatClientInterface class with given ip address and serverPort.
   * @param ip the ip address of the server
   * @param serverPort the port number of the server
   */
  public ChatClientInterface(String ip, int serverPort) {
    this.outputMessageQueue = new LinkedBlockingQueue<>();
    this.ip = ip;
    this.serverPort = serverPort;
  }

  /**
   * The method that starts the client interface. It also starts two threads, input reader thread and
   * client-server communicator thread to help with input reading and server communicating.
   */
  public void startClientInterface() {

    System.out.println("Enter your username: ");
    try {
      this.chatServerCommunicator = new ChatServerCommunicator(this.ip, this.serverPort, this, this.outputMessageQueue);
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
    BlockingQueue<String> userInputQueue = new LinkedBlockingQueue<>();
    ClientInputReader inputReader = new ClientInputReader(userInputQueue);
    Thread inputReaderThread = new Thread(inputReader);
    inputReaderThread.start();

    while (userInputQueue.isEmpty()) {
      try {
        Thread.sleep(LONG_SLEEP_TIME);
      } catch (InterruptedException e) {
        throw new RuntimeException(e);
      }
    }
    this.username = userInputQueue.poll();


    Thread communicatorThread = new Thread(this.chatServerCommunicator);
    communicatorThread.start();



    // Wait for the communicator to start.
    try {
      Thread.sleep(SHORT_SLEEP_TIME);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
    while (!this.chatServerCommunicator.isConnected.get()) {
      if (!this.chatServerCommunicator.isRunning.get()) {
        break;
      }
      else {
        try {
          Thread.sleep(SHORT_SLEEP_TIME);
        } catch (InterruptedException e) {
          throw new RuntimeException(e);
        }
      }
    }

    while (this.chatServerCommunicator.isRunning.get() || !this.outputMessageQueue.isEmpty()) {

      if (!this.outputMessageQueue.isEmpty()) {
        try {
          System.out.println(this.outputMessageQueue.take());
          System.out.flush();
        } catch (InterruptedException e) {
          throw new RuntimeException(e);
        }
      }

      String line = userInputQueue.poll();
      if (line == null) {
        continue;
      }
      if (EXIT_COMMAND.equals(line)) {
        break;
      }
      handleInputCommands(line);
    }
    this.chatServerCommunicator.close();

    while (!this.outputMessageQueue.isEmpty()) {
      System.out.println(this.outputMessageQueue.poll());
      System.out.flush();
    }

    try {
      communicatorThread.join();
      inputReaderThread.join();
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A helper method that handles the user input.
   * @param line the line read from System.in
   */
  private void handleInputCommands(String line) {
    String[] parts = line.split(INPUT_DELIMITER, SPLIT_NUMBER);
    String command = parts[COMMAND_INDEX];
    String firstArg = parts.length > FIRST_ARG_INDEX ? parts[FIRST_ARG_INDEX] : "";
    switch (command) {
      case LOGOFF_COMMAND:
      case QUERY_COMMAND:
        if (!firstArg.equals("")) {
          System.out.println("Invalid command. Type '?' to list available commands.");
        }
        else {
          chatServerCommunicator.takeUserInput(parts);
        }
        break;
      case BROADCAST_COMMAND:
        if (firstArg.equals("")) {
          System.out.println("Missing message.");
        }
        else {
          this.chatServerCommunicator.takeUserInput(parts);
        }
        break;
      case LIST_COMMAND:
        listAllCommands();
        break;
      default:
        if (command.startsWith(DIRECT_COMMAND)) {
          if (firstArg.equals("")) {
            System.out.println("Missing message.");
          }
          else {
            this.chatServerCommunicator.takeUserInput(parts);
          }
        }
        else if (command.startsWith(INSULT_COMMAND)){
          if (!firstArg.equals("")) {
            System.out.println("Invalid command. Type '?' to list available commands.");
          }
          else {
            this.chatServerCommunicator.takeUserInput(parts);
          }
        }
        else {
          System.out.println("Invalid command. Type '?' to list available commands.");
        }
    }
  }

  /**
   * A helper method that lists available commands.
   */
  private void listAllCommands() {
    System.out.println("Available commands:");
    System.out.println("? - list available commands");
    System.out.println("logoff - Disconnect from server");
    System.out.println("who - Get list of connected users");
    System.out.println("@user <username> <message> - Send direct message to user");
    System.out.println("@all <message> - Send broadcast message");
    System.out.println("!user <username> - Send an insult to user");
    System.out.println("exit - Exit the program");
  }

  /**
   * A method that gets the username of the client.
   * @return a string representing the username
   */
  public synchronized String getUsername() {
    return this.username;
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
    return Objects.hash(this.username);
  }

  /**
   * The main method that runs the server.
   * @param args the input arguments
   */
  public static void main(String[] args) {
    if (args.length != MAIN_ARG_LENGTH) {
      System.out.println("Please invoke the program with <ip> <port>.");
    }
    else {
      ChatClientInterface chatClientInterface = new ChatClientInterface(args[IP_INDEX], Integer.parseInt(args[PORT_NUMBER_INDEX]));
      chatClientInterface.startClientInterface();
    }
  }
}
