package controll;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Vector;

public class ChatServerr {
	private static final int PORT = 1235;
	private static Vector<ClientHandlerr> clients = new Vector<>();
	
	public static void main(String[] args) {	
		try(ServerSocket serverSocket = new ServerSocket(PORT)) {
			System.out.println("Chat Server started on port " + PORT);

			while(true) {
				Socket clientSocket= serverSocket.accept();
				System.out.println("New client connected: " + clientSocket);

				ClientHandlerr clientHandler = new ClientHandlerr(clientSocket);
				clients.add(clientHandler);
				new Thread(clientHandler).start();
				
				
			}
			
		} catch  (IOException e) {
			System.err.println("Server exception: " + e.getMessage());
			e.printStackTrace();
		}
	}
	
	public static void broadcastMessagee(String messene, ClientHandlerr send) {
		for(ClientHandlerr client : clients) {
//			if(client !=send) {
				client.sendMessage(messene);
//			}
		}
	}
	
	   public static void broadcastFile(String filename, long fileSize, byte[] fileData, String senderName) {
	        for (ClientHandlerr client : clients) {
	            if (client.isConnected()) {
	                client.sendFile(filename, fileSize, fileData, senderName);
	            }
	        }
	    }
	public static void removeClient(ClientHandlerr client) {
		clients.remove(client);
		System.out.println("Client disconnected: " + client.getSocket());
		broadcastMessagee("A user has left the chat.", null); 
	}
	
    

}

class ClientHandlerr implements Runnable {
    
    private Socket clientSocket;
    private DataInputStream dataIn;
    private DataOutputStream dataOut;
    private String clientName;
    private boolean connected = true;
    
    public ClientHandlerr(Socket socket) {
        this.clientSocket = socket;
        try {
            dataIn = new DataInputStream(clientSocket.getInputStream());
            dataOut = new DataOutputStream(clientSocket.getOutputStream());
        } catch (IOException e) {
            System.err.println("Error setting up streams for client: " + e.getMessage());
            connected = false;
        }
    }
    
    public Socket getSocket() {
        return clientSocket;
    }
    
    public boolean isConnected() {
        return connected && !clientSocket.isClosed();
    }
    
    public void sendMessage(String message) {
        if (!isConnected()) return;
        
        try {
            dataOut.writeUTF("MESSAGE");
            dataOut.writeUTF(message);
            dataOut.flush();
        } catch (IOException e) {
            System.err.println("Error sending message to " + clientName + ": " + e.getMessage());
            disconnect();
        }
    }
    
    public void sendFile(String filename, long fileSize, byte[] fileData, String senderName) {
        if (!isConnected()) return;
        
        try {
            dataOut.writeUTF("FILE");
            dataOut.writeUTF(senderName);
            dataOut.writeUTF(filename);
            dataOut.writeLong(fileSize);
            dataOut.write(fileData);
            dataOut.flush();
        } catch (IOException e) {
            System.err.println("Error sending file to " + clientName + ": " + e.getMessage());
            disconnect();
        }
    }
    
    private void disconnect() {
        connected = false;
        try {
            if (dataIn != null) dataIn.close();
            if (dataOut != null) dataOut.close();
            if (clientSocket != null) clientSocket.close();
        } catch (IOException e) {
            System.err.println("Error closing resources: " + e.getMessage());
        }
    }
    
    @Override
    public void run() {
        try {
            // Nhận tên client
            clientName = dataIn.readUTF();
            System.out.println(clientName + " has joined the chat.");
            ChatServerr.broadcastMessagee(clientName + " has joined the chat.", this);
            
            while (connected && !clientSocket.isClosed()) {	
                String messageType = dataIn.readUTF();
                
                if ("MESSAGE".equals(messageType)) {
                    String message = dataIn.readUTF();
                    System.out.println(clientName + ": " + message);
                    ChatServerr.broadcastMessagee(clientName + ": " + message, this);
//                    ChatServerr.broadcastFile(filename, fileSize, fileData, clientName);
                    
                } else if ("FILE".equals(messageType)) {
                    String filename = dataIn.readUTF();
                    long fileSize = dataIn.readLong();
                    
                    byte[] fileData = new byte[(int) fileSize];
                    dataIn.readFully(fileData);
                    
                    System.out.println(clientName + " sent a file: " + filename);
                    ChatServerr.broadcastFile(filename, fileSize, fileData, clientName);
//                    ChatServerr.broadcastMessagee(clientName + " sent a file: " + filename, this);
                }
            }
            
        } catch (IOException e) {
            System.err.println(clientName + " disconnected: " + e.getMessage());
        } finally {
            disconnect();
            ChatServerr.removeClient(this);
        }
    }
}

//class ClientHandlerr implements Runnable{
//	
//	private Socket clientSocket;
//	private BufferedReader in;
//	private PrintWriter out;
//	private String clientname;
//	
//	  private DataInputStream dataIn;
//	    private DataOutputStream dataOut;
//	
//	
//
//	public ClientHandlerr(Socket socket ){
//       this.clientSocket=socket;
//       try {
//    	   in=new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
//    	   out= new PrintWriter(clientSocket.getOutputStream(), true);
//    	   
//    	   dataIn = new DataInputStream(clientSocket.getInputStream());
//           dataOut = new DataOutputStream(clientSocket.getOutputStream());
//           
//           
//       }catch (IOException e) {
//			System.err.println("Error setting up streams for client: " + e.getMessage());
//		}
//	 }
//	
//
//	public Socket getSocket() {
//		return clientSocket;
//	}
//	
//	public void sendMessage(String message) {
//		out.println(message);
//	}
//	
//	
//	  public void sendFile(String filename, long fileSize, byte[] fileData) {
//	        try {
//	            out.println("FILE:" + filename + ":" + fileSize); // Gửi thông báo file
//	            dataOut.writeLong(fileSize); // Gửi kích thước file
//	            dataOut.write(fileData); // Gửi dữ liệu file
//	            dataOut.flush();
//	        } catch (IOException e) {
//	            System.err.println("Error sending file to client: " + e.getMessage());
//	        }
//	    }
//
//
//	@Override
//	public void run() {
//
//		try {
//			clientname=in.readLine();
//			System.out.println(clientname + " has joined the chat.");
//			ChatServerr.broadcastMessagee(clientname + " has joined the chat.", this);
//			
//			String message;
//			
//			 while ((message = in.readLine()) != null) {
//	                if (message.startsWith("FILE:")) {
//	                    // Xử lý nhận file
//	                    String[] parts = message.split(":", 3);
//	                    String filename = parts[1];
//	                    long fileSize = Long.parseLong(parts[2]);
//
//	                    // Đọc dữ liệu file
//	                    byte[] fileData = new byte[(int) fileSize];
//	                    dataIn.readFully(fileData);
//
//	                    System.out.println(clientname + " sent a file: " + filename);
//	                    // Chuyển tiếp file và thông báo đến tất cả client
//	                    ChatServerr.broadcastFile(filename, fileSize, fileData, this);
//	                    ChatServerr.broadcastMessagee(clientname + " sent a file: " + filename, this);
//	                } else {
//	                    // Xử lý tin nhắn văn bản
//	                    System.out.println(clientname + ": " + message);
//	                    ChatServerr.broadcastMessagee(clientname + ": " + message, this);
//	                }
//	            }
//			
//		} catch (IOException e) {
//			System.err.println(clientname + " disconnected unexpectedly: " + e.getMessage());
//		} finally {
//			try {
//				clientSocket.close();
//				in.close();
//				out.close();
//				dataIn.close();
//                dataOut.close();
//				ChatServerr.removeClient(this);
//				
//			} catch (IOException e) {
//				System.err.println("Error closing client resources: " + e.getMessage());
//			}
//		
//		}
//	}
//	
//}
