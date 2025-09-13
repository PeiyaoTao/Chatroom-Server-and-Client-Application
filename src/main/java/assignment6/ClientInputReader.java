package assignment6;

import java.util.Scanner;
import java.util.concurrent.BlockingQueue;

/**
 * The ClientInputReader class that captures the user input and store it in the blocking queue.
 */
public class ClientInputReader implements Runnable {
  private final BlockingQueue<String> inputQueue;
  private final Scanner scanner;

  /**
   * Constructs a new ClientInputReader object with given input queue.
   * @param inputQueue the given blocking queue to store user input
   */
  public ClientInputReader(BlockingQueue<String> inputQueue) {
    this.inputQueue = inputQueue;
    this.scanner = new Scanner(System.in);
  }

  /**
   * The run method that keeps reading user input and store into queue.
   */
  @Override
  public void run() {
    while (true) {
      if (scanner.hasNextLine()) {
        String input = scanner.nextLine();
        try {
          this.inputQueue.put(input);
        } catch (InterruptedException e) {
          throw new RuntimeException(e);
        }
        if ("exit".equals(input) || ("logoff".equals(input))) {
          break;
        }
      }
    }
    scanner.close();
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
    return super.hashCode();
  }
}
