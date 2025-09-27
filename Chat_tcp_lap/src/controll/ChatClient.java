package controll;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Random;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class ChatClient extends JFrame {
	 private static final String SERVER_ADDRESS = "localhost"; // Địa chỉ IP của Server
	    private static final int SERVER_PORT = 1235;

	    private JTextArea messageArea;
	    private JTextField messageInput;
	    private PrintWriter out;
	    private String clientName;

	    public ChatClient() {
	        super("Chat Client");
	        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
	        setSize(400, 500);
	        setLocationRelativeTo(null); // Đặt cửa sổ ở giữa màn hình

	        // Lấy tên client từ người dùng
	        clientName = JOptionPane.showInputDialog(this, "Enter your name:", "Client Name", JOptionPane.PLAIN_MESSAGE);
	        if (clientName == null || clientName.trim().isEmpty()) {
	            clientName = "Guest" + new Random().nextInt(1000); // Tên mặc định nếu không nhập
	        }
	        setTitle("Chat Client - " + clientName);

	        // Cài đặt giao diện người dùng
	        messageArea = new JTextArea();
	        messageArea.setEditable(false);
	        JScrollPane scrollPane = new JScrollPane(messageArea);
	        add(scrollPane, BorderLayout.CENTER);

	        messageInput = new JTextField();
	        messageInput.addActionListener(new ActionListener() {
	            @Override
	            public void actionPerformed(ActionEvent e) {
	                String message = messageInput.getText();
	                if (message != null && !message.trim().isEmpty()) {
	                    out.println(message); // Gửi tin nhắn đến server
	                    messageInput.setText(""); // Xóa nội dung input
	                }
	            }
	        });
	        add(messageInput, BorderLayout.SOUTH);

	        setVisible(true);

	        connectToServer();
	    }

	    private void connectToServer() {
	        try {
	            Socket socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
	            System.out.println("Connected to chat server.");

	            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
	            out = new PrintWriter(socket.getOutputStream(), true);

	            out.println(clientName); // Gửi tên client cho server ngay sau khi kết nối

	            // Luồng để đọc tin nhắn từ server
	            new Thread(new Runnable() {
	                @Override
	                public void run() {
	                    String line;
	                    try {
	                        while ((line = in.readLine()) != null) {
	                            messageArea.append(line + "\n");
	                        }
	                    } catch (IOException e) {
	                        System.err.println("Disconnected from server: " + e.getMessage());
	                        messageArea.append("Disconnected from server.\n");
	                    } finally {
	                        try {
	                            socket.close();
	                            in.close();
	                            out.close();
	                        } catch (IOException e) {
	                            System.err.println("Error closing client resources: " + e.getMessage());
	                        }
	                    }
	                }
	            }).start();

	        } catch (IOException e) {
	            System.err.println("Could not connect to server: " + e.getMessage());
	            JOptionPane.showMessageDialog(this, "Could not connect to server. Please check if the server is running.", "Connection Error", JOptionPane.ERROR_MESSAGE);
	            System.exit(1);
	        }
	    }

	    public static void main(String[] args) {
	        SwingUtilities.invokeLater(new Runnable() {
	            @Override
	            public void run() {
	                new ChatClient();
	            }
	        });
	    }
	}