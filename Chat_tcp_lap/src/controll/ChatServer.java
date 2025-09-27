package controll;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Vector;

public class ChatServer {

	private static final int PORT = 1235;
	private static Vector<ClientHandler> clients = new Vector<>();

	public static void main(String[] args) {
		try (ServerSocket serverSocket = new ServerSocket(PORT)) {
			System.out.println("Chat Server started on port " + PORT);

			while (true) {
				Socket clientSocket = serverSocket.accept();
				System.out.println("New client connected: " + clientSocket);

				ClientHandler clientHandler = new ClientHandler(clientSocket);
				clients.add(clientHandler);
				new Thread(clientHandler).start();
			}
		} catch (IOException e) {
			System.err.println("Server exception: " + e.getMessage());
			e.printStackTrace();
		}
	}

	// Phương thức để gửi tin nhắn đến tất cả các client
	public static void broadcastMessage(String message, ClientHandler sender) {
		for (ClientHandler client : clients) {
			if (client != sender) { // Không gửi tin nhắn lại cho chính người gửi
				client.sendMessage(message);
			}
		}
	}

	// Xử lý khi một client ngắt kết nối
	public static void removeClient(ClientHandler client) {
		clients.remove(client);
		System.out.println("Client disconnected: " + client.getSocket());
		broadcastMessage("A user has left the chat.", null); // Thông báo cho người khác
	}
}

class ClientHandler implements Runnable {
	private Socket clientSocket;
	private BufferedReader in;
	private PrintWriter out;
	private String clientName;

	public ClientHandler(Socket socket) {
		this.clientSocket = socket;
		try {
			in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
			out = new PrintWriter(clientSocket.getOutputStream(), true);
		} catch (IOException e) {
			System.err.println("Error setting up streams for client: " + e.getMessage());
		}
	}

	public Socket getSocket() {
		return clientSocket;
	}

	public void sendMessage(String message) {
		out.println(message);
	}

	@Override
	public void run() {
		try {
			// Đọc tên client (ví dụ: client gửi tên của mình ngay sau khi kết nối)
			clientName = in.readLine();
			System.out.println(clientName + " has joined the chat.");
			ChatServer.broadcastMessage(clientName + " has joined the chat.", this);

			String message;
			while ((message = in.readLine()) != null) {
				System.out.println(clientName + ": " + message);
				ChatServer.broadcastMessage(clientName + ": " + message, this);
			}
		} catch (IOException e) {
			System.err.println(clientName + " disconnected unexpectedly: " + e.getMessage());
		} finally {
			try {
				clientSocket.close();
				in.close();
				out.close();
				ChatServer.removeClient(this);
			} catch (IOException e) {
				System.err.println("Error closing client resources: " + e.getMessage());
			}
		}
	}
}
