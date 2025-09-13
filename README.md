# Chat Server and Client Application

This chat server and client application provides real-time communication between multiple clients 
through a central server. The server is capable of handling up to 10 clients simultaneously, 
allowing users to send both direct and broadcast messages.

## Running the Program

### Command line

#### Server Startup
To launch the server, execute the command with the specified `port`:
```bash
java ChatServer <port>
```
#### Client Startup
To start the client, provide the server's `IP address` and `port` as arguments:
```bash
java ChatClientInterface <ip_address> <port>
```
### Intellij
In IntelliJ, input the program arguments in the Run/Debug configurations before executing ChatServer
and ChatClientInterface.

## Key Components
### Server side
- `ChatServer`: Main server class, listens for client connections on a given port.
- `ClientHandler`: Manages the communication between server and client, ensuring message integrity 
                   and protocol adherence.

### Client side
- `ChatClientInterface`: Client-side interface, handles user input and server responses.
- `ChatServerCommunicator`: Manages the communication between client and server, ensuring message 
                            integrity and protocol adherence.
- `ClientInputReader`: Reads user input for client interface.

## Assumptions
- The network connection is stable with minimal latency.
- The server's chosen port is not already in use.
- Usernames are unique and distinct from the reserved identifier 'all'.

## Ensuring Correctness
- The server terminates connections from clients sending malformed messages.
- The client will shut down upon receiving error messages from the server or detecting a disconnection.

