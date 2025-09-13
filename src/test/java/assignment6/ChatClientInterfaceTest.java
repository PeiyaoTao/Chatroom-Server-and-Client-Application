package assignment6;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChatClientInterfaceTest {

  ChatClientInterface test;
  private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
  private final String input = "aha\n?\nlogoff sda\n@all\n!user 1 2\nsdaas\n@user\nexit\n";
  private final InputStream in = new ByteArrayInputStream(input.getBytes());
  private final PrintStream originalOut = System.out;
  private final InputStream originalIn = System.in;

  @BeforeEach
  void setUp() {
    System.setOut(new PrintStream(outContent));
    System.setIn(in);
    test = new ChatClientInterface("localhost", 8080);
  }

  @AfterEach
  public void restoreStreams() {
    System.setOut(originalOut);
    System.setIn(originalIn);
  }

  @Test
  void testErrorInput() {

    ChatServer chatServer = new ChatServer(8080);
    Thread serverThread = new Thread(() -> {
      try {
        chatServer.startServer();
      } catch (Exception e) {
        throw new RuntimeException(e);
      }
    });
    serverThread.start();

    try {
      Thread.sleep(1000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }

    test = new ChatClientInterface("localhost", 8080);
    assertNull(test.getUsername());
    test.startClientInterface();
    assertEquals("aha", test.getUsername());

    chatServer.shutdown();
    try {
      serverThread.join();
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }

    String printedOutput = outContent.toString();
    assertEquals("""
        Server started and listening on port 8080
        Enter your username:\s
        There are 0 other connected clients.
        Available commands:
        ? - list available commands
        logoff - Disconnect from server
        who - Get list of connected users
        @user <username> <message> - Send direct message to user
        @all <message> - Send broadcast message
        !user <username> - Send an insult to user
        exit - Exit the program
        Invalid command. Type '?' to list available commands.
        Missing message.
        Invalid command. Type '?' to list available commands.
        Invalid command. Type '?' to list available commands.
        Missing message.
        Closing client socket...
        Server is shutting down...
        Server shutdown complete.""", printedOutput.trim());
  }

  @Test
  void testEquals() {
    ChatClientInterface another = new ChatClientInterface("localhost", 8080);
    assertFalse(test.equals(another));
  }

  @Test
  void testHashCode() {
    assertEquals(test.hashCode(), test.hashCode());
  }
}