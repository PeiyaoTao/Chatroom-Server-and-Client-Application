package assignment6;

/**
 * The Enum of chatroom protocols.
 */
public enum ChatroomProtocol {
  /** CONNECT_MESSAGE has value 19. */
  CONNECT_MESSAGE(19),
  /** CONNECT_RESPONSE has value 20. */
  CONNECT_RESPONSE(20),
  /** DISCONNECT_MESSAGE has value 21. */
  DISCONNECT_MESSAGE(21),
  /** QUERY_CONNECTED_USERS has value 22. */
  QUERY_CONNECTED_USERS(22),
  /** QUERY_USER_RESPONSE has value 23. */
  QUERY_USER_RESPONSE(23),
  /** BROADCAST_MESSAGE has value 24. */
  BROADCAST_MESSAGE(24),
  /** DIRECT_MESSAGE has value 25. */
  DIRECT_MESSAGE(25),
  /** FAILED_MESSAGE has value 26. */
  FAILED_MESSAGE(26),
  /** SEND_INSULT has value 27. */
  SEND_INSULT(27);


  private final int value;

  /**
   * Constructs a new ChatroomProtocol object that takes a value.
   * @param value the value of the protocol
   */
  ChatroomProtocol(int value) {
    this.value = value;
  }

  /**
   * A getter method that gets the value of the enum.
   * @return the value of the enum
   */
  public int getValue() {
    return value;
  }

  /**
   * A method that converts value to chatroom protocol.
   * @param value the value to convert
   * @return a chatroom protocol or null
   */
  public static ChatroomProtocol fromInt(int value) {
    for (ChatroomProtocol protocol : ChatroomProtocol.values()) {
      if (protocol.getValue() == value) {
        return protocol;
      }
    }
    return null;
  }
}
