package assignment6;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.Socket;
import org.junit.jupiter.api.Test;

class ChatServerTest {

  @Test
  void startServer() {
    ChatServer test = new ChatServer(8080);
    Thread serverThread = new Thread(() -> {
      try {
        test.startServer();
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

    try {
      Socket testSocket1 = new Socket("localhost", 8080);
      assertTrue(testSocket1.isConnected());
      Socket testSocket2 = new Socket("localhost", 8080);
      assertTrue(testSocket2.isConnected());
      Socket testSocket3 = new Socket("localhost", 8080);
      assertTrue(testSocket3.isConnected());
      Socket testSocket4 = new Socket("localhost", 8080);
      assertTrue(testSocket4.isConnected());
      Socket testSocket5 = new Socket("localhost", 8080);
      assertTrue(testSocket5.isConnected());
      Socket testSocket6 = new Socket("localhost", 8080);
      assertTrue(testSocket6.isConnected());
      Socket testSocket7 = new Socket("localhost", 8080);
      assertTrue(testSocket7.isConnected());
      Socket testSocket8 = new Socket("localhost", 8080);
      assertTrue(testSocket8.isConnected());
      Socket testSocket9 = new Socket("localhost", 8080);
      assertTrue(testSocket9.isConnected());
      Socket testSocket10 = new Socket("localhost", 8080);
      assertTrue(testSocket10.isConnected());
    } catch (IOException e) {
      throw new RuntimeException(e);
    } finally {
      test.shutdown();
      try {
        serverThread.join();
      } catch (InterruptedException e) {
        throw new RuntimeException(e);
      }
    }
  }

  @Test
  void broadcastMessage() {
    ChatServer test = new ChatServer(8080);
    assertFalse(test.broadcastMessage("notExist", "message"));
    test.shutdown();
  }

  @Test
  void directMessage() {
    ChatServer test = new ChatServer(8080);
    assertFalse(test.directMessage("notExist", "notExist", "message", false));
    test.shutdown();
  }

  @Test
  void removeClient() {
    // To-do
  }

  @Test
  void addClient() {
    // To-do
  }

  @Test
  void getClientHandlerList() {
    ChatServer test = new ChatServer(8080);
    assertNotNull(test.getClientHandlerList());
    assertTrue(test.getClientHandlerList().isEmpty());
    test.shutdown();
  }

  @Test
  void testEquals() {
    ChatServer test = new ChatServer(8080);
    assertTrue(test.equals(test));
    assertFalse(test.equals(new Object()));
    assertFalse(test.equals(null));

    ChatServer notSame = new ChatServer(8000);
    assertFalse(test.equals(notSame));
    test.shutdown();
    notSame.shutdown();
  }
}