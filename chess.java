// ChessApp.java
import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.List;
public class chess {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            LoginFrame login = new LoginFrame();
            login.setVisible(true);
        });
    }
}
class AuthManager {
    private final Path usersFile;
    public AuthManager() {
        String home = System.getProperty("user.home");
        Path dir = Paths.get(home, ".chessapp");
        try {
            if (!Files.exists(dir)) Files.createDirectories(dir);
        } catch (IOException e) {
            e.printStackTrace();
        }
        usersFile = dir.resolve("users.txt");
        try {
            if (!Files.exists(usersFile)) Files.createFile(usersFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    public boolean signup(String username, String password) {
        username = username.trim().toLowerCase();
        if (username.isEmpty() || password.isEmpty()) return false;
        Map<String, String> users = readUsers();
        if (users.containsKey(username)) return false; // already exists
        String hash = hashPassword(password);
        try (BufferedWriter bw = Files.newBufferedWriter(usersFile, StandardOpenOption.APPEND)) {
            bw.write(username + ":" + hash);
            bw.newLine();
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    public boolean login(String username, String password) {
        username = username.trim().toLowerCase();
        Map<String, String> users = readUsers();
        String stored = users.get(username);
        if (stored == null) return false;
        String hash = hashPassword(password);
        return stored.equals(hash);
    }
    private Map<String, String> readUsers() {
        Map<String, String> map = new HashMap<>();
        try (BufferedReader br = Files.newBufferedReader(usersFile)) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(":", 2);
                if (parts.length == 2) map.put(parts[0], parts[1]);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return map;
    }

    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}

/* --------------------- Login / Signup UI --------------------- */

class LoginFrame extends JFrame {
    private final AuthManager auth;
    private final CardLayout cards;
    private final JPanel cardPanel;
    private final JLabel msgLabel;

    public LoginFrame() {
        auth = new AuthManager();
        setTitle("Chess App - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 300);
        setLocationRelativeTo(null);

        cards = new CardLayout();
        cardPanel = new JPanel(cards);

        JPanel loginPanel = createLoginPanel();
        JPanel signupPanel = createSignupPanel();

        cardPanel.add(loginPanel, "LOGIN");
        cardPanel.add(signupPanel, "SIGNUP");

        add(cardPanel, BorderLayout.CENTER);

        msgLabel = new JLabel(" ");
        msgLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(msgLabel, BorderLayout.SOUTH);
    }

    private JPanel createLoginPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblTitle = new JLabel("Welcome — Chess App");
        lblTitle.setFont(lblTitle.getFont().deriveFont(18f));
        lblTitle.setHorizontalAlignment(SwingConstants.CENTER);

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();

        JButton loginBtn = new JButton("Login");
        JButton gotoSignup = new JButton("Create account");

        loginBtn.addActionListener(e -> {
            String user = username.getText();
            String pass = new String(password.getPassword());
            if (user.isEmpty() || pass.isEmpty()) {
                showMessage("Enter username & password");
                return;
            }
            boolean ok = auth.login(user, pass);
            if (ok) {
                showMessage("Login successful. Launching game...");
                SwingUtilities.invokeLater(() -> {
                    dispose();
                    ChessGameFrame game = new ChessGameFrame(user);
                    game.setVisible(true);
                });
            } else {
                showMessage("Login failed. Check credentials.");
            }
        });

        gotoSignup.addActionListener(e -> {
            cards.show(cardPanel, "SIGNUP");
            showMessage("Create a new account");
        });

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        p.add(lblTitle, c);
        c.gridwidth = 1;
        c.gridy++;
        p.add(new JLabel("Username:"), c);
        c.gridx = 1;
        p.add(username, c);
        c.gridx = 0; c.gridy++;
        p.add(new JLabel("Password:"), c);
        c.gridx = 1;
        p.add(password, c);
        c.gridy++; c.gridx = 0;
        p.add(loginBtn, c);
        c.gridx = 1;
        p.add(gotoSignup, c);

        return p;
    }

    private JPanel createSignupPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel lbl = new JLabel("Create account");
        lbl.setFont(lbl.getFont().deriveFont(16f));

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        JPasswordField confirm = new JPasswordField();

        JButton createBtn = new JButton("Sign up");
        JButton backBtn = new JButton("Back to login");

        createBtn.addActionListener(e -> {
            String u = username.getText();
            String p1 = new String(password.getPassword());
            String p2 = new String(confirm.getPassword());
            if (u.isEmpty() || p1.isEmpty()) {
                showMessage("Enter username & password");
                return;
            }
            if (!p1.equals(p2)) {
                showMessage("Passwords do not match");
                return;
            }
            boolean ok = auth.signup(u, p1);
            if (ok) {
                showMessage("Account created. You can log in now.");
                cards.show(cardPanel, "LOGIN");
            } else {
                showMessage("Failed to create account. Username may exist.");
            }
        });

        backBtn.addActionListener(e -> {
            cards.show(cardPanel, "LOGIN");
            showMessage("Back to login");
        });

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        p.add(lbl, c);
        c.gridwidth = 1;
        c.gridy++;
        p.add(new JLabel("Username:"), c);
        c.gridx = 1;
        p.add(username, c);
        c.gridx = 0; c.gridy++;
        p.add(new JLabel("Password:"), c);
        c.gridx = 1;
        p.add(password, c);
        c.gridx = 0; c.gridy++;
        p.add(new JLabel("Confirm Password:"), c);
        c.gridx = 1;
        p.add(confirm, c);
        c.gridy++; c.gridx = 0;
        p.add(createBtn, c);
        c.gridx = 1;
        p.add(backBtn, c);

        return p;
    }

    private void showMessage(String m) {
        msgLabel.setText(m);
    }
}

/* --------------------- Chess Game Frame (refactored 'helo') --------------------- */

class ChessGameFrame extends JFrame {
    private Board board;
    private Square selectedSquare = null;
    private List<Square> highlightedSquares = new ArrayList<>();
    private JPanel boardPanel;
    private JLabel statusLabel;
    public final String username;

    public ChessGameFrame(String username) {
        this.username = username;
        setTitle("Chess Game - " + username + " (White) vs AI (Black)");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        board = new Board();
        boardPanel = new JPanel(new GridLayout(8, 8));
        boardPanel.setPreferredSize(new Dimension(640, 640));
        statusLabel = new JLabel("Your turn (White)");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(boardPanel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        initializeBoard();
        pack();
        setLocationRelativeTo(null);
        setVisible(true);

        // add menu
        JMenuBar mb = new JMenuBar();
        JMenu game = new JMenu("Game");
        JMenuItem newGame = new JMenuItem("New Game");
        JMenuItem exit = new JMenuItem("Exit");
        newGame.addActionListener(e -> {
            board = new Board();
            selectedSquare = null;
            highlightedSquares.clear();
            initializeBoard();
            statusLabel.setText("Your turn (White)");
        });
        exit.addActionListener(e -> dispose());
        game.add(newGame);
        game.add(exit);
        mb.add(game);
        setJMenuBar(mb);
    }

    private void initializeBoard() {
        boardPanel.removeAll();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Square square = board.getSquare(row, col);
                ChessSquareButton btn = new ChessSquareButton(square);
                btn.setFocusPainted(false);
                Color bgColor = (row + col) % 2 == 0 ? new Color(240, 217, 181) : new Color(181, 136, 99);
                btn.setBackground(bgColor);
                btn.setBaseColor(bgColor);
                final int r = row, c = col;
                btn.addActionListener(e -> handleSquareClick(r, c));
                boardPanel.add(btn);
            }
        }
        boardPanel.revalidate();
        boardPanel.repaint();
    }

    private void handleSquareClick(int row, int col) {
        Square clickedSquare = board.getSquare(row, col);
        if (selectedSquare == null) {
            if (clickedSquare.getPiece() != null && clickedSquare.getPiece().isWhite() && board.isWhiteTurn()) {
                selectedSquare = clickedSquare;
                highlightedSquares = board.getLegalMoves(selectedSquare);
                updateBoardDisplay();
            }
        } else {
            if (highlightedSquares.contains(clickedSquare)) {
                board.movePiece(selectedSquare, clickedSquare);
                selectedSquare = null;
                highlightedSquares.clear();
                updateBoardDisplay();
                if (board.isCheckmate(!board.isWhiteTurn())) {
                    statusLabel.setText("Checkmate! You win!");
                    disableBoard();
                } else if (board.isStalemate(!board.isWhiteTurn())) {
                    statusLabel.setText("Stalemate! Draw!");
                    disableBoard();
                } else {
                    statusLabel.setText("AI is thinking...");
                    SwingUtilities.invokeLater(() -> makeAIMove());
                }
            } else {
                selectedSquare = null;
                highlightedSquares.clear();
                updateBoardDisplay();
            }
        }
    }

    private void makeAIMove() {
        List<Move> allMoves = board.getAllLegalMoves(false);
        if (!allMoves.isEmpty()) {
            Move randomMove = allMoves.get(new Random().nextInt(allMoves.size()));
            board.movePiece(randomMove.from, randomMove.to);
            updateBoardDisplay();
            if (board.isCheckmate(true)) {
                statusLabel.setText("Checkmate! AI wins!");
                disableBoard();
            } else if (board.isStalemate(true)) {
                statusLabel.setText("Stalemate! Draw!");
                disableBoard();
            } else {
                statusLabel.setText(board.isInCheck(true) ? "Your turn (White) - Check!" : "Your turn (White)");
            }
        }
    }

    private void updateBoardDisplay() {
        Component[] components = boardPanel.getComponents();
        int index = 0;
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                ChessSquareButton btn = (ChessSquareButton) components[index++];
                Square square = board.getSquare(row, col);
                Color bgColor = (row + col) % 2 == 0 ? new Color(240, 217, 181) : new Color(181, 136, 99);
                if (selectedSquare != null && selectedSquare.getRow() == row && selectedSquare.getCol() == col) {
                    btn.setBackground(new Color(255, 255, 0, 150));
                } else if (highlightedSquares.contains(square)) {
                    btn.setBackground(new Color(124, 252, 0, 150));
                } else {
                    btn.setBackground(bgColor);
                }
                btn.setSquare(square);
                btn.repaint();
            }
        }
    }

    private void disableBoard() {
        for (Component comp : boardPanel.getComponents()) {
            comp.setEnabled(false);
        }
    }
}

/* --------------------- Chess engine classes (Board, Square, Piece...) ---------------------
   I reused and adapted your chess code. Kept the same move generation and drawing logic.
   --------------------------------------------------------------------------- */

class Board {
    private Square[][] squares = new Square[8][8];
    private boolean whiteTurn = true;
    private Square enPassantSquare = null;

    public Board() {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                squares[row][col] = new Square(row, col);
            }
        }
        setupPieces();
    }

    private void setupPieces() {
        squares[0][0].setPiece(new Piece(PieceType.ROOK, false));
        squares[0][1].setPiece(new Piece(PieceType.KNIGHT, false));
        squares[0][2].setPiece(new Piece(PieceType.BISHOP, false));
        squares[0][3].setPiece(new Piece(PieceType.QUEEN, false));
        squares[0][4].setPiece(new Piece(PieceType.KING, false));
        squares[0][5].setPiece(new Piece(PieceType.BISHOP, false));
        squares[0][6].setPiece(new Piece(PieceType.KNIGHT, false));
        squares[0][7].setPiece(new Piece(PieceType.ROOK, false));
        for (int col = 0; col < 8; col++) {
            squares[1][col].setPiece(new Piece(PieceType.PAWN, false));
        }
        squares[7][0].setPiece(new Piece(PieceType.ROOK, true));
        squares[7][1].setPiece(new Piece(PieceType.KNIGHT, true));
        squares[7][2].setPiece(new Piece(PieceType.BISHOP, true));
        squares[7][3].setPiece(new Piece(PieceType.QUEEN, true));
        squares[7][4].setPiece(new Piece(PieceType.KING, true));
        squares[7][5].setPiece(new Piece(PieceType.BISHOP, true));
        squares[7][6].setPiece(new Piece(PieceType.KNIGHT, true));
        squares[7][7].setPiece(new Piece(PieceType.ROOK, true));
        for (int col = 0; col < 8; col++) {
            squares[6][col].setPiece(new Piece(PieceType.PAWN, true));
        }
    }

    public Square getSquare(int row, int col) {
        return squares[row][col];
    }

    public boolean isWhiteTurn() {
        return whiteTurn;
    }

    public List<Square> getLegalMoves(Square from) {
        List<Square> moves = new ArrayList<>();
        Piece piece = from.getPiece();
        if (piece == null) return moves;
        List<Square> pseudoLegalMoves = getPseudoLegalMoves(from);
        for (Square to : pseudoLegalMoves) {
            if (isLegalMove(from, to)) {
                moves.add(to);
            }
        }
        return moves;
    }

    private List<Square> getPseudoLegalMoves(Square from) {
        List<Square> moves = new ArrayList<>();
        Piece piece = from.getPiece();
        if (piece == null) return moves;
        int row = from.getRow(), col = from.getCol();
        switch (piece.getType()) {
            case PAWN:
                int direction = piece.isWhite() ? -1 : 1;
                int startRow = piece.isWhite() ? 6 : 1;
                if (isValid(row + direction, col) && getSquare(row + direction, col).getPiece() == null) {
                    moves.add(getSquare(row + direction, col));
                    if (row == startRow && getSquare(row + 2 * direction, col).getPiece() == null) {
                        moves.add(getSquare(row + 2 * direction, col));
                    }
                }
                for (int dc : new int[]{-1, 1}) {
                    if (isValid(row + direction, col + dc)) {
                        Square target = getSquare(row + direction, col + dc);
                        if (target.getPiece() != null && target.getPiece().isWhite() != piece.isWhite()) {
                            moves.add(target);
                        }
                        if (target == enPassantSquare) {
                            moves.add(target);
                        }
                    }
                }
                break;
            case KNIGHT:
                int[][] knightMoves = {{-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}};
                for (int[] move : knightMoves) {
                    int nr = row + move[0], nc = col + move[1];
                    if (isValid(nr, nc)) {
                        Square target = getSquare(nr, nc);
                        if (target.getPiece() == null || target.getPiece().isWhite() != piece.isWhite()) {
                            moves.add(target);
                        }
                    }
                }
                break;
            case BISHOP:
                addSlidingMoves(moves, row, col, piece, new int[][]{{1,1},{1,-1},{-1,1},{-1,-1}});
                break;
            case ROOK:
                addSlidingMoves(moves, row, col, piece, new int[][]{{1,0},{-1,0},{0,1},{0,-1}});
                break;
            case QUEEN:
                addSlidingMoves(moves, row, col, piece, new int[][]{{1,1},{1,-1},{-1,1},{-1,-1},{1,0},{-1,0},{0,1},{0,-1}});
                break;
            case KING:
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) continue;
                        int nr = row + dr, nc = col + dc;
                        if (isValid(nr, nc)) {
                            Square target = getSquare(nr, nc);
                            if (target.getPiece() == null || target.getPiece().isWhite() != piece.isWhite()) {
                                moves.add(target);
                            }
                        }
                    }
                }
                break;
        }
        return moves;
    }

    private void addSlidingMoves(List<Square> moves, int row, int col, Piece piece, int[][] directions) {
        for (int[] dir : directions) {
            int nr = row + dir[0], nc = col + dir[1];
            while (isValid(nr, nc)) {
                Square target = getSquare(nr, nc);
                if (target.getPiece() == null) {
                    moves.add(target);
                } else {
                    if (target.getPiece().isWhite() != piece.isWhite()) {
                        moves.add(target);
                    }
                    break;
                }
                nr += dir[0];
                nc += dir[1];
            }
        }
    }

    private boolean isValid(int row, int col) {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    private boolean isLegalMove(Square from, Square to) {
        Piece movedPiece = from.getPiece();
        Piece capturedPiece = to.getPiece();
        boolean isWhite = movedPiece.isWhite();
        from.setPiece(null);
        to.setPiece(movedPiece);
        boolean inCheck = isInCheck(isWhite);
        from.setPiece(movedPiece);
        to.setPiece(capturedPiece);
        return !inCheck;
    }

    public boolean isInCheck(boolean white) {
        Square kingSquare = findKing(white);
        if (kingSquare == null) return false;
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col].getPiece();
                if (piece != null && piece.isWhite() != white) {
                    List<Square> moves = getPseudoLegalMoves(squares[row][col]);
                    if (moves.contains(kingSquare)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private Square findKing(boolean white) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col].getPiece();
                if (piece != null && piece.getType() == PieceType.KING && piece.isWhite() == white) {
                    return squares[row][col];
                }
            }
        }
        return null;
    }

    public void movePiece(Square from, Square to) {
        Piece piece = from.getPiece();
        if (piece == null) return;
        if (piece.getType() == PieceType.PAWN && to == enPassantSquare) {
            int captureRow = piece.isWhite() ? to.getRow() + 1 : to.getRow() - 1;
            getSquare(captureRow, to.getCol()).setPiece(null);
        }
        enPassantSquare = null;
        if (piece.getType() == PieceType.PAWN && Math.abs(from.getRow() - to.getRow()) == 2) {
            enPassantSquare = getSquare((from.getRow() + to.getRow()) / 2, from.getCol());
        }
        if (piece.getType() == PieceType.PAWN && (to.getRow() == 0 || to.getRow() == 7)) {
            piece = new Piece(PieceType.QUEEN, piece.isWhite()); // auto-promote to queen
        }
        to.setPiece(piece);
        from.setPiece(null);
        whiteTurn = !whiteTurn;
    }

    public List<Move> getAllLegalMoves(boolean white) {
        List<Move> moves = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Square from = squares[row][col];
                if (from.getPiece() != null && from.getPiece().isWhite() == white) {
                    for (Square to : getLegalMoves(from)) {
                        moves.add(new Move(from, to));
                    }
                }
            }
        }
        return moves;
    }

    public boolean isCheckmate(boolean white) {
        return isInCheck(white) && getAllLegalMoves(white).isEmpty();
    }

    public boolean isStalemate(boolean white) {
        return !isInCheck(white) && getAllLegalMoves(white).isEmpty();
    }
}

class Square {
    private final int row, col;
    private Piece piece;
    public Square(int row, int col) {
        this.row = row;
        this.col = col;
    }
    public int getRow() { return row; }
    public int getCol() { return col; }
    public Piece getPiece() { return piece; }
    public void setPiece(Piece piece) { this.piece = piece; }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Square)) return false;
        Square s = (Square) o;
        return row == s.row && col == s.col;
    }
    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }
}

class Piece {
    private PieceType type;
    private final boolean white;
    public Piece(PieceType type, boolean white) {
        this.type = type;
        this.white = white;
    }
    public PieceType getType() { return type; }
    public boolean isWhite() { return white; }
    public String getSymbol() {
        String[] symbols = white ?
            new String[]{"♙", "♘", "♗", "♖", "♕", "♔"} :
            new String[]{"♟", "♞", "♝", "♜", "♛", "♚"};
        return symbols[type.ordinal()];
    }
}

enum PieceType {
    PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING
}

class Move {
    Square from, to;
    public Move(Square from, Square to) {
        this.from = from;
        this.to = to;
    }
}

/* --------------------- UI: Custom JButton with piece drawing --------------------- */

class ChessSquareButton extends JButton {
    private Square square;
    public Color baseColor;

    public ChessSquareButton(Square square) {
        this.square = square;
        setOpaque(true);
        setBorderPainted(false);
    }

    public void setSquare(Square square) {
        this.square = square;
    }

    public void setBaseColor(Color color) {
        this.baseColor = color;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (square != null && square.getPiece() != null) {
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int size = Math.min(w, h);
            int offsetX = (w - size) / 2;
            int offsetY = (h - size) / 2;
            Piece piece = square.getPiece();
            drawPiece(g2d, piece, offsetX, offsetY, size);
        }
    }

    private void drawPiece(Graphics2D g2d, Piece piece, int x, int y, int size) {
        boolean isWhite = piece.isWhite();
        Color pieceColor = isWhite ? Color.WHITE : Color.BLACK;
        Color outlineColor = isWhite ? Color.BLACK : Color.WHITE;
        g2d.setStroke(new BasicStroke(2));
        int padding = size / 8;
        int centerX = x + size / 2;
        int centerY = y + size / 2;
        switch (piece.getType()) {
            case PAWN:
                drawPawn(g2d, centerX, centerY, size - 2 * padding, pieceColor, outlineColor);
                break;
            case KNIGHT:
                drawKnight(g2d, centerX, centerY, size - 2 * padding, pieceColor, outlineColor);
                break;
            case BISHOP:
                drawBishop(g2d, centerX, centerY, size - 2 * padding, pieceColor, outlineColor);
                break;
            case ROOK:
                drawRook(g2d, centerX, centerY, size - 2 * padding, pieceColor, outlineColor);
                break;
            case QUEEN:
                drawQueen(g2d, centerX, centerY, size - 2 * padding, pieceColor, outlineColor);
                break;
            case KING:
                drawKing(g2d, centerX, centerY, size - 2 * padding, pieceColor, outlineColor);
                break;
        }
    }

    // drawing helper methods (kept close to your initial art)
    private void drawPawn(Graphics2D g2d, int cx, int cy, int size, Color fill, Color outline) {
        int baseY = cy + size / 3;
        int headRadius = size / 5;
        g2d.setColor(fill);
        g2d.fillOval(cx - headRadius, cy - size / 3 - headRadius, headRadius * 2, headRadius * 2);
        g2d.setColor(outline);
        g2d.drawOval(cx - headRadius, cy - size / 3 - headRadius, headRadius * 2, headRadius * 2);
        int[] xPoints = {cx - size / 6, cx + size / 6, cx + size / 4, cx - size / 4};
        int[] yPoints = {cy - size / 6, cy - size / 6, baseY, baseY};
        g2d.setColor(fill);
        g2d.fillPolygon(xPoints, yPoints, 4);
        g2d.setColor(outline);
        g2d.drawPolygon(xPoints, yPoints, 4);
    }

    private void drawKnight(Graphics2D g2d, int cx, int cy, int size, Color fill, Color outline) {
        int baseY = cy + size / 3;
        g2d.setColor(fill);
        g2d.fillRect(cx - size / 3, baseY - size / 8, size * 2 / 3, size / 8);
        g2d.setColor(outline);
        g2d.drawRect(cx - size / 3, baseY - size / 8, size * 2 / 3, size / 8);
        int[] xPoints = {cx - size / 6, cx - size / 6, cx - size / 8, cx + size / 8, cx + size / 6, cx + size / 8, cx};
        int[] yPoints = {baseY - size / 8, cy - size / 4, cy - size / 2, cy - size / 2, cy - size / 6, cy, baseY - size / 8};
        g2d.setColor(fill);
        g2d.fillPolygon(xPoints, yPoints, 7);
        g2d.setColor(outline);
        g2d.drawPolygon(xPoints, yPoints, 7);
        g2d.fillOval(cx - size / 16, cy - size / 3, size / 16, size / 16);
    }

    private void drawBishop(Graphics2D g2d, int cx, int cy, int size, Color fill, Color outline) {
        int baseY = cy + size / 3;
        g2d.setColor(fill);
        g2d.fillRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        g2d.setColor(outline);
        g2d.drawRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        int[] xPoints = {cx - size / 6, cx + size / 6, cx + size / 8, cx - size / 8};
        int[] yPoints = {baseY - size / 10, baseY - size / 10, cy - size / 4, cy - size / 4};
        g2d.setColor(fill);
        g2d.fillPolygon(xPoints, yPoints, 4);
        g2d.setColor(outline);
        g2d.drawPolygon(xPoints, yPoints, 4);
        int topRadius = size / 6;
        g2d.setColor(fill);
        g2d.fillOval(cx - topRadius, cy - size / 3 - topRadius, topRadius * 2, topRadius * 2);
        g2d.setColor(outline);
        g2d.drawOval(cx - topRadius, cy - size / 3 - topRadius, topRadius * 2, topRadius * 2);
        g2d.drawLine(cx, cy - size / 2, cx, cy - size / 2 + size / 8);
        g2d.drawLine(cx - size / 12, cy - size / 2 + size / 16, cx + size / 12, cy - size / 2 + size / 16);
    }

    private void drawRook(Graphics2D g2d, int cx, int cy, int size, Color fill, Color outline) {
        int baseY = cy + size / 3;
        int width = size / 2;
        g2d.setColor(fill);
        g2d.fillRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        g2d.setColor(outline);
        g2d.drawRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        g2d.setColor(fill);
        g2d.fillRect(cx - width / 2, cy - size / 3, width, size / 2);
        g2d.setColor(outline);
        g2d.drawRect(cx - width / 2, cy - size / 3, width, size / 2);
        int battlementWidth = width / 3;
        for (int i = 0; i < 3; i++) {
            if (i % 2 == 0) {
                g2d.setColor(fill);
                g2d.fillRect(cx - width / 2 + i * battlementWidth, cy - size / 2, battlementWidth, size / 6);
                g2d.setColor(outline);
                g2d.drawRect(cx - width / 2 + i * battlementWidth, cy - size / 2, battlementWidth, size / 6);
            }
        }
    }

    private void drawQueen(Graphics2D g2d, int cx, int cy, int size, Color fill, Color outline) {
        int baseY = cy + size / 3;
        g2d.setColor(fill);
        g2d.fillRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        g2d.setColor(outline);
        g2d.drawRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        int[] xPoints = {cx - size / 5, cx + size / 5, cx + size / 3, cx - size / 3};
        int[] yPoints = {baseY - size / 10, baseY - size / 10, cy - size / 6, cy - size / 6};
        g2d.setColor(fill);
        g2d.fillPolygon(xPoints, yPoints, 4);
        g2d.setColor(outline);
        g2d.drawPolygon(xPoints, yPoints, 4);
        int crownY = cy - size / 2;
        int[] crownX = {cx - size / 3, cx - size / 6, cx, cx + size / 6, cx + size / 3};
        int[] crownYPoints = {cy - size / 6, crownY, cy - size / 6, crownY, cy - size / 6};
        g2d.setColor(fill);
        for (int i = 0; i < crownX.length; i++) {
            g2d.fillOval(crownX[i] - size / 16, crownYPoints[i] - size / 16, size / 8, size / 8);
        }
        g2d.setColor(outline);
        for (int i = 0; i < crownX.length; i++) {
            g2d.drawOval(crownX[i] - size / 16, crownYPoints[i] - size / 16, size / 8, size / 8);
        }
        for (int i = 0; i < crownX.length - 1; i++) {
            g2d.drawLine(crownX[i], crownYPoints[i], crownX[i + 1], crownYPoints[i + 1]);
        }
    }

    private void drawKing(Graphics2D g2d, int cx, int cy, int size, Color fill, Color outline) {
        int baseY = cy + size / 3;
        g2d.setColor(fill);
        g2d.fillRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        g2d.setColor(outline);
        g2d.drawRect(cx - size / 3, baseY - size / 10, size * 2 / 3, size / 10);
        int[] xPoints = {cx - size / 5, cx + size / 5, cx + size / 4, cx - size / 4};
        int[] yPoints = {baseY - size / 10, baseY - size / 10, cy - size / 6, cy - size / 6};
        g2d.setColor(fill);
        g2d.fillPolygon(xPoints, yPoints, 4);
        g2d.setColor(outline);
        g2d.drawPolygon(xPoints, yPoints, 4);
        g2d.setColor(fill);
        g2d.fillRect(cx - size / 4, cy - size / 3, size / 2, size / 8);
        g2d.setColor(outline);
        g2d.drawRect(cx - size / 4, cy - size / 3, size / 2, size / 8);
        int crossSize = size / 4;
        g2d.setStroke(new BasicStroke(3));
        g2d.drawLine(cx, cy - size / 2, cx, cy - size / 2 + crossSize);
        g2d.drawLine(cx - crossSize / 2, cy - size / 2 + crossSize / 2, cx + crossSize / 2, cy - size / 2 + crossSize / 2);
        g2d.setStroke(new BasicStroke(2));
    }
}
