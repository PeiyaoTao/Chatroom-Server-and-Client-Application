package assignment6;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChatServerCommunicatorTest {

  ChatClientInterface clientInterface;
  private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
  private final String input = "aha\n@all This is a broadcast message.\nwho\n!aha\n@aha This is a direct message.\nlogoff\n";
  private final InputStream in = new ByteArrayInputStream(input.getBytes());
  private final PrintStream originalOut = System.out;
  private final InputStream originalIn = System.in;

  @BeforeEach
  void setUp() {
    System.setOut(new PrintStream(outContent));
    System.setIn(in);
    clientInterface = new ChatClientInterface("localhost", 8080);
  }

  @AfterEach
  public void restoreStreams() {
    System.setOut(originalOut);
    System.setIn(originalIn);
  }

  @Test
  void run() {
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

    clientInterface.startClientInterface();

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
        aha: This is a broadcast message.

        aha -> aha: You are so hardworking that even a dolphin would want to celebrate with you.
        aha -> aha: This is a direct message.
        You are no longer connected.
        Closing client socket...
        Server is shutting down...
        Server shutdown complete.""", printedOutput.trim());
  }
}