package controll;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class ChatClientt extends JFrame {
    private static final String SERVER_ADDRESS = "localhost";
    private static final int SERVER_PORT = 1235;

    private JList<String> messageArea;
    private DefaultListModel<String> messageListModel;
    private JTextField messageInput;
    private DataOutputStream dataOut;
    private String clientName;
    private Map<Integer, File> filePaths;

    public ChatClientt() {
        super("Chat Client");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 500);
        setLocationRelativeTo(null);

        clientName = JOptionPane.showInputDialog(this, "Enter your name:", "Client Name", JOptionPane.PLAIN_MESSAGE);
        if (clientName == null || clientName.trim().isEmpty()) {
            clientName = "Guest" + new Random().nextInt(1000);
        }
        setTitle("Chat Client - " + clientName);

        setupUI();
        connectToServer();
    }

    private void setupUI() {
        messageListModel = new DefaultListModel<>();
        messageArea = new JList<>(messageListModel);
        messageArea.setCellRenderer(new MessageRenderer(clientName));
        filePaths = new HashMap<>();

        messageArea.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    int index = messageArea.locationToIndex(e.getPoint());
                    if (index >= 0) {
                        File file = filePaths.get(index);
                        if (file != null && file.exists()) {
                            try {
                                Desktop.getDesktop().open(file);
                            } catch (IOException ex) {
                                JOptionPane.showMessageDialog(ChatClientt.this,
                                    "Error opening file: " + ex.getMessage(),
                                    "Error", JOptionPane.ERROR_MESSAGE);
                            }
                        }
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(messageArea);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        messageInput = new JTextField();
        messageInput.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String message = messageInput.getText();
                if (!message.trim().isEmpty()) {
                    try {
                        dataOut.writeUTF("MESSAGE");
                        dataOut.writeUTF(message);
                        dataOut.flush();
                        messageInput.setText("");
                    } catch (IOException ioException) {
                        JOptionPane.showMessageDialog(ChatClientt.this,
                            "Error sending message: " + ioException.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        });
        bottomPanel.add(messageInput, BorderLayout.CENTER);

        JButton sendFileButton = new JButton("Send File");
        sendFileButton.addActionListener(e -> sendFile());
        bottomPanel.add(sendFileButton, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        setVisible(true);
    }

    private void sendFile() {
        JFileChooser fileChooser = new JFileChooser();
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            if (file.length() > Integer.MAX_VALUE) {
                JOptionPane.showMessageDialog(this, "File is too large.", "File Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try (FileInputStream fis = new FileInputStream(file)) {
                // Hiển thị file trên giao diện của client ngay lập tức
//                int index = messageListModel.size();
//                messageListModel.addElement("FILE:" + clientName + ":" + file.getName());
//                filePaths.put(index, file);
                SwingUtilities.invokeLater(() -> messageArea.ensureIndexIsVisible(messageListModel.size() - 1));

                // Gửi thông tin file và dữ liệu đến server
                dataOut.writeUTF("FILE");
                dataOut.writeUTF(file.getName());
                dataOut.writeLong(file.length());
                byte[] fileData = new byte[(int) file.length()];
                fis.read(fileData);
                dataOut.write(fileData);
                dataOut.flush();
            } catch (IOException e) {
                System.err.println("Error sending file: " + e.getMessage());
                JOptionPane.showMessageDialog(this, "Error sending file: " + e.getMessage(), "File Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void connectToServer() {
        try {
            Socket socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            System.out.println("Connected to chat server.");

            DataInputStream dataIn = new DataInputStream(socket.getInputStream());
            dataOut = new DataOutputStream(socket.getOutputStream());

            // Gửi tên client đến server
            dataOut.writeUTF(clientName);
            dataOut.flush();

            new Thread(() -> {
                try {
                    while (true) {
                        String messageType = dataIn.readUTF();

                        if ("MESSAGE".equals(messageType)) {
                            String message = dataIn.readUTF();
                            int index = messageListModel.size();
                            messageListModel.addElement(message);
                            filePaths.put(index, null);
                            SwingUtilities.invokeLater(() ->
                                messageArea.ensureIndexIsVisible(messageListModel.size() - 1)
                            );
                        } else if ("FILE".equals(messageType)) {
                            String senderName = dataIn.readUTF();
                            String filename = dataIn.readUTF();
                            long fileSize = dataIn.readLong();

                            byte[] fileData = new byte[(int) fileSize];
                            dataIn.readFully(fileData);

                            File downloadDir = new File("downloads");
                            if (!downloadDir.exists()) {
                                downloadDir.mkdir();
                            }
                            File file = new File(downloadDir, filename);
//                            try (FileOutputStream fos = new FileOutputStream(file)) {
//                                fos.write(fileData);
//                            }

                            int index = messageListModel.size();
                            messageListModel.addElement("FILE:" + senderName + ":" + filename);
                            filePaths.put(index, file);
                            SwingUtilities.invokeLater(() ->
                                messageArea.ensureIndexIsVisible(messageListModel.size() - 1)
                            );
                        }
                    }
                } catch (IOException e) {
                    System.err.println("Disconnected from server: " + e.getMessage());
                    messageListModel.addElement("Disconnected from server.");
                    filePaths.put(messageListModel.size() - 1, null);
                    SwingUtilities.invokeLater(() ->
                        messageArea.ensureIndexIsVisible(messageListModel.size() - 1)
                    );
                } finally {
                    try {
                        socket.close();
                    } catch (IOException e) {
                        System.err.println("Error closing client socket: " + e.getMessage());
                    }
                }
            }).start();

        } catch (IOException e) {
            System.err.println("Could not connect to server: " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Could not connect to server. Please check if the server is running.",
                                        "Connection Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private class MessageRenderer extends DefaultListCellRenderer {
        private String clientName;

        public MessageRenderer(String clientName) {
            this.clientName = clientName;
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                    boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

            String message = (String) value;
            boolean isFile = message.startsWith("FILE:");
            String displayMessage = message;

            if (isFile) {
                String[] parts = message.split(":", 3);
                String sender = parts[1];
                String fileName = parts[2];
                displayMessage = String.format("%s sent a file: %s (click to open)", sender, fileName);
                setForeground(Color.BLUE);
                setFont(getFont().deriveFont(getFont().getStyle() | java.awt.Font.ITALIC));
            } else {	
                setForeground(Color.BLACK);
                setFont(getFont().deriveFont(getFont().getStyle() & ~java.awt.Font.ITALIC));
            }

            if (message.contains(clientName + ":") || message.startsWith("FILE:" + clientName + ":")) {
                setHorizontalAlignment(RIGHT);
            } else {
                setHorizontalAlignment(LEFT);
            }

            setText(displayMessage);
            return this;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ChatClientt::new);
    }
}