package assignment6;

import static org.junit.jupiter.api.Assertions.*;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ClientHandlerTest {

  @Test
  void successfulRun() {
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

    try (Socket testSocket = new Socket("localhost", 8080)) {
      DataOutputStream out = new DataOutputStream(testSocket.getOutputStream());
      DataInputStream in = new DataInputStream(testSocket.getInputStream());

      // Test hashcode.
      ClientHandler clientHandler = new ClientHandler(testSocket, chatServer);
      assertEquals(clientHandler.hashCode(), clientHandler.hashCode());

      // CONNECT_MESSAGE
      out.writeInt(19);
      out.writeByte(' ');
      String clientName = "aha";
      byte[] clientNameBytes = clientName.getBytes(StandardCharsets.UTF_8);
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);

      assertEquals(20, in.readInt());
      in.readByte();
      assertEquals(true, in.readBoolean());
      in.readByte();
      String responseMessage = "There are 0 other connected clients.";
      byte[] responseMessageBytes = responseMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(responseMessageBytes.length, in.readInt());
      in.readByte();
      byte[] responseByteArray = new byte[responseMessageBytes.length];
      in.readFully(responseByteArray);
      assertEquals(responseMessage, new String(responseByteArray, StandardCharsets.UTF_8));

      // CONNECT_RESPONSE
      out.writeInt(20);
      out.writeByte(' ');
      out.writeBoolean(true);
      out.writeByte(' ');
      out.writeInt(responseMessageBytes.length);
      out.writeByte(' ');
      out.write(responseMessageBytes);

      assertEquals(26, in.readInt());
      in.readByte();
      String connectResponseFailMessage = "Protocol recognized but should not be handled by the server.";
      byte[] connectResponseFailMessageBytes = connectResponseFailMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(connectResponseFailMessageBytes.length, in.readInt());
      in.readByte();
      byte[] connectResponseFailMessageByteArray = new byte[connectResponseFailMessageBytes.length];
      in.readFully(connectResponseFailMessageByteArray);
      assertEquals(connectResponseFailMessage, new String(connectResponseFailMessageByteArray, StandardCharsets.UTF_8));

      // QUERY_USERS
      out.writeInt(22);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);

      assertEquals(23, in.readInt());
      in.readByte();
      assertEquals(0, in.readInt());

      // QUERY_RESPONSE
      out.writeInt(23);
      out.writeByte(' ');
      out.writeInt(1);
      out.writeByte(' ');
      String otherName = "other";
      byte[] otherNameBytes = otherName.getBytes(StandardCharsets.UTF_8);
      out.writeInt(otherNameBytes.length);
      out.writeByte(' ');
      out.write(otherNameBytes);

      assertEquals(26, in.readInt());
      in.readByte();
      String queryResponseFailMessage = "Protocol recognized but should not be handled by the server.";
      byte[] queryResponseFailMessageBytes = queryResponseFailMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(queryResponseFailMessageBytes.length, in.readInt());
      in.readByte();
      byte[] queryResponseFailMessageByteArray = new byte[queryResponseFailMessageBytes.length];
      in.readFully(queryResponseFailMessageByteArray);
      assertEquals(queryResponseFailMessage, new String(queryResponseFailMessageByteArray, StandardCharsets.UTF_8));

      // BROADCAST_MESSAGE
      out.writeInt(24);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);
      out.writeByte(' ');
      String broadcastMessage = "This is a broadcast message.";
      byte[] broadcastMessageBytes = broadcastMessage.getBytes(StandardCharsets.UTF_8);
      out.writeInt(broadcastMessageBytes.length);
      out.writeByte(' ');
      out.write(broadcastMessageBytes);

      assertEquals(24, in.readInt());
      in.readByte();
      assertEquals(clientNameBytes.length, in.readInt());
      in.readByte();
      byte[] broadcastReceiveSenderNameByteArray = new byte[clientNameBytes.length];
      in.readFully(broadcastReceiveSenderNameByteArray);
      assertEquals(clientName, new String(broadcastReceiveSenderNameByteArray, StandardCharsets.UTF_8));
      in.readByte();
      String broadcastReceiveMessage = "aha: This is a broadcast message.";
      byte[] broadcastReceiveMessageBytes = broadcastReceiveMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(broadcastReceiveMessageBytes.length, in.readInt());
      in.readByte();
      byte[] broadCastReceiveMessageByteArray = new byte[broadcastReceiveMessageBytes.length];
      in.readFully(broadCastReceiveMessageByteArray);
      assertEquals(broadcastReceiveMessage, new String(broadCastReceiveMessageByteArray, StandardCharsets.UTF_8));

      // DIRECT_MESSAGE
      out.writeInt(25);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);
      out.writeByte(' ');
      String directMessage = "This is a direct message.";
      byte[] directMessageBytes = directMessage.getBytes(StandardCharsets.UTF_8);
      out.writeInt(directMessageBytes.length);
      out.writeByte(' ');
      out.write(directMessageBytes);

      assertEquals(25, in.readInt());
      in.readByte();
      assertEquals(clientNameBytes.length, in.readInt());
      in.readByte();
      byte[] directReceiveSenderNameByteArray = new byte[clientNameBytes.length];
      in.readFully(directReceiveSenderNameByteArray);
      assertEquals(clientName, new String(directReceiveSenderNameByteArray, StandardCharsets.UTF_8));
      in.readByte();
      assertEquals(clientNameBytes.length, in.readInt());
      in.readByte();
      byte[] directReceiveReceiverNameByteArray = new byte[clientNameBytes.length];
      in.readFully(directReceiveReceiverNameByteArray);
      assertEquals(clientName, new String(directReceiveReceiverNameByteArray, StandardCharsets.UTF_8));
      in.readByte();
      String directReceiveMessage = "aha -> aha: This is a direct message.";
      byte[] directReceiveMessageBytes = directReceiveMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(directReceiveMessageBytes.length, in.readInt());
      in.readByte();
      byte[] directReceiveMessageByteArray = new byte[directReceiveMessageBytes.length];
      in.readFully(directReceiveMessageByteArray);
      assertEquals(directReceiveMessage, new String(directReceiveMessageByteArray, StandardCharsets.UTF_8));

      // FAIL_MESSAGE
      out.writeInt(26);
      out.writeByte(' ');
      String failMessageReceived = "This is a fail message.";
      byte[] failMessageReceivedBytes = failMessageReceived.getBytes(StandardCharsets.UTF_8);
      out.writeInt(failMessageReceivedBytes.length);
      out.writeByte(' ');
      out.write(failMessageReceivedBytes);

      assertEquals(26, in.readInt());
      in.readByte();
      String failMessageFailMessage = "Protocol recognized but should not be handled by the server.";
      byte[] failMessageFailMessageBytes = failMessageFailMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(failMessageFailMessageBytes.length, in.readInt());
      in.readByte();
      byte[] failMessageFailMessageByteArray = new byte[failMessageFailMessageBytes.length];
      in.readFully(failMessageFailMessageByteArray);
      assertEquals(failMessageFailMessage, new String(failMessageFailMessageByteArray, StandardCharsets.UTF_8));

      // SEND_INSULT
      out.writeInt(27);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);

      assertEquals(27, in.readInt());
      in.readByte();
      assertEquals(clientNameBytes.length, in.readInt());
      in.readByte();
      byte[] insultSenderNameByteArray = new byte[clientNameBytes.length];
      in.readFully(insultSenderNameByteArray);
      assertEquals(clientName, new String(insultSenderNameByteArray, StandardCharsets.UTF_8));
      in.readByte();
      assertEquals(clientNameBytes.length, in.readInt());
      in.readByte();
      byte[] insultReceiveReceiverNameByteArray = new byte[clientNameBytes.length];
      in.readFully(insultReceiveReceiverNameByteArray);
      assertEquals(clientName, new String(insultReceiveReceiverNameByteArray, StandardCharsets.UTF_8));
      in.readByte();
      int insultMessageLength = in.readInt();
      in.readByte();
      byte[] insultMessageReceivedBytes = new byte[insultMessageLength];
      in.readFully(insultMessageReceivedBytes);
      assertEquals("aha -> aha: You are so hardworking that even a dolphin would want to celebrate with you.",
          new String(insultMessageReceivedBytes, StandardCharsets.UTF_8));

      // DISCONNECT_MESSAGE
      out.writeInt(21);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);

      assertEquals(20, in.readInt());
      in.readByte();
      assertEquals(true, in.readBoolean());
      in.readByte();
      String disconnectResponseMessage = "You are no longer connected.";
      byte[] disconnectResponseMessageBytes = disconnectResponseMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(disconnectResponseMessageBytes.length, in.readInt());
      in.readByte();
      byte[] disconnectResponseByteArray = new byte[disconnectResponseMessageBytes.length];
      in.readFully(disconnectResponseByteArray);
      assertEquals(disconnectResponseMessage, new String(disconnectResponseByteArray, StandardCharsets.UTF_8));

    } catch (IOException e) {
      throw new RuntimeException(e);
    } finally {
      chatServer.shutdown();
      try {
        serverThread.join();
      } catch (InterruptedException e) {
        throw new RuntimeException(e);
      }
    }
  }

  @Test
  void connectIssueRun() {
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

    try (Socket testSocket = new Socket("localhost", 8080)) {
      DataOutputStream out = new DataOutputStream(testSocket.getOutputStream());
      DataInputStream in = new DataInputStream(testSocket.getInputStream());

      // CONNECT_MESSAGE
      out.writeInt(19);
      out.writeByte(' ');
      String clientName = "aha";
      byte[] clientNameBytes = clientName.getBytes(StandardCharsets.UTF_8);
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);

      assertEquals(20, in.readInt());
      in.readByte();
      assertEquals(true, in.readBoolean());
      in.readByte();
      String responseMessage = "There are 0 other connected clients.";
      byte[] responseMessageBytes = responseMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(responseMessageBytes.length, in.readInt());
      in.readByte();
      byte[] responseByteArray = new byte[responseMessageBytes.length];
      in.readFully(responseByteArray);
      assertEquals(responseMessage, new String(responseByteArray, StandardCharsets.UTF_8));

      // Connect again. should receive connect response saying already connected.
      out.writeInt(19);
      out.writeByte(' ');
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);

      assertEquals(20, in.readInt());
      in.readByte();
      assertEquals(false, in.readBoolean());
      in.readByte();
      String doubleConnectResponseMessage = "Already connected to the server.";
      byte[] doubleConnectResponseMessageBytes = doubleConnectResponseMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(doubleConnectResponseMessageBytes.length, in.readInt());
      in.readByte();
      byte[] doubleConnectResponseMessageByteArray = new byte[doubleConnectResponseMessageBytes.length];
      in.readFully(doubleConnectResponseMessageByteArray);
      assertEquals(doubleConnectResponseMessage, new String(doubleConnectResponseMessageByteArray, StandardCharsets.UTF_8));

    } catch (IOException e) {
      throw new RuntimeException(e);
    } finally {
      chatServer.shutdown();
      try {
        serverThread.join();
      } catch (InterruptedException e) {
        throw new RuntimeException(e);
      }
    }
  }

  @Test
  void missingFirstHandshakeRun() {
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

    try (Socket testSocket = new Socket("localhost", 8080)) {
      DataOutputStream out = new DataOutputStream(testSocket.getOutputStream());
      DataInputStream in = new DataInputStream(testSocket.getInputStream());

      // Not connect message, should receive fail message and close.
      out.writeInt(21);
      out.writeByte(' ');
      String clientName = "aha";
      byte[] clientNameBytes = clientName.getBytes(StandardCharsets.UTF_8);
      out.writeInt(clientNameBytes.length);
      out.writeByte(' ');
      out.write(clientNameBytes);

      assertEquals(26, in.readInt());
      in.readByte();
      String failMessage = "Client is not connected to server.";
      byte[] failMessageBytes = failMessage.getBytes(StandardCharsets.UTF_8);
      assertEquals(failMessageBytes.length, in.readInt());
      in.readByte();
      byte[] failMessageByteArray = new byte[failMessageBytes.length];
      in.readFully(failMessageByteArray);
      assertEquals(failMessage, new String(failMessageByteArray, StandardCharsets.UTF_8));

    } catch (IOException e) {
      throw new RuntimeException(e);
    } finally {
      chatServer.shutdown();
      try {
        serverThread.join();
      } catch (InterruptedException e) {
        throw new RuntimeException(e);
      }
    }
  }
}