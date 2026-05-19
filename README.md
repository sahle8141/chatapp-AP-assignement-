# Java Chat Application

A multi-client realtime chat application built with Java and JavaFX.

---

## Prerequisites

### 1. JDK 21 or higher

### 2. JavaFX SDK 21 or higher

---

## Project Structure

```
chat_App/
├── .vscode/
│   └── tasks.json
├── bin/            ← VS Code creates this automatically
└── src/
    ├── ChatApplication.java
    ├── ChatController.java
    ├── ChatServer.java
    ├── ChatView.java
    ├── ClientHandler.java
    ├── MessagePacket.java
    ├── NetworkClient.java
    ├── PacketType.java
    └── ServerConfig.java
```

---

## Option A — Running with VS Code Tasks

This is the easiest way. The `tasks.json` file in `.vscode/` gives you
ready-made buttons to start the server and clients.

### Step 1 — Open the project

Open the `chat_App` folder in VS Code. Wait for the Java extension to
finish loading (watch the spinner in the bottom status bar).

### Step 2 — Start the server

1. Go to **Terminal → Run Task…** in the menu bar
2. Select **Chat: Start Server**

A new terminal opens and you should see:

```
INFO: Server listening on port 9090
```

Leave this terminal open. The server must keep running the whole time.

### Step 3 — Start the first client

1. Go to **Terminal → Run Task…**
2. Select **Chat: Start Client**

A chat window opens. Enter:

- Host: `localhost`
- Port: `9090`
- Name: any username you like

Click **Connect**. The status label turns green when connected.

### Step 4 — Start more clients

To open additional chat windows while the server is already running:

1. Go to **Terminal → Run Task…**
2. Select **Chat: Start Client 2** for a second window
3. Select **Chat: Start Client 3** for a third window
4. Select **Chat: Start Client 4** for a fourth window

### Step 5 — Stop everything

- **Close a client:** click the X on the chat window
- **Stop the server:** click on the server terminal and press `Ctrl + C`

---

## Option B — Running Manually from the Terminal

### Step 1 — Open VS Code and wait for compile

Open the `chat_App` folder in VS Code. The Java extension compiles all
`.java` files into the `bin/` folder automatically. Wait for the status
bar at the bottom to finish loading before continuing.

### Step 2 — Open a terminal

Go to **Terminal → New Terminal** in the menu bar.

### Step 3 — Start the server

**Windows:**

```
java -cp bin ChatServer
```

### Step 4 — Open a second terminal

### Step 5 — Start the first client

**Windows:**

```
java --module-path "C:\javafx-sdk-25.0.1\lib" --add-modules javafx.controls -cp bin ChatApplication
```

Replace the path with wherever your JavaFX SDK is.

### Step 6 — Start more clients

For each additional client you want to open:

1. Click **+** in the terminal panel to open another new terminal
2. Run the same client command from Step 5 in that terminal
3. Each command opens a new chat window

### Step 7 — Connect in each window

In every chat window that opens:

- Host: `localhost`
- Port: `9090`
- Name: a unique username for that client

Click **Connect**. The status bar turns green when connected.

---

## Sending Messages

Type in the text box at the bottom of any chat window and press
**Enter** or click **Send**. The message appears in every connected
client window instantly.

---

## Sending Files

1. Click the **📎** button in any chat window
2. Pick any image, PDF, or audio file from your computer
3. The file uploads to the server and a link appears in all chat windows
4. Any user can click the link to open the file in their default app

---
