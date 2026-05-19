import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

public final class MessagePacket implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final PacketType type;
    private final String     senderName;
    private final String     recipient;
    private final String     textBody;
    private final String     fileName;
    private final long       fileSize;
    private final byte[]     payload;
    private final int        chunkIndex;
    private final boolean    lastChunk;
    private final Instant    timestamp;

    private MessagePacket(PacketType type, String senderName, String recipient,
                          String textBody, String fileName, long fileSize,
                          byte[] payload, int chunkIndex, boolean lastChunk) {
        this.type       = type;
        this.senderName = senderName;
        this.recipient  = recipient;
        this.textBody   = textBody;
        this.fileName   = fileName;
        this.fileSize   = fileSize;
        this.payload    = (payload != null) ? payload.clone() : null;
        this.chunkIndex = chunkIndex;
        this.lastChunk  = lastChunk;
        this.timestamp  = Instant.now();
    }

    public static MessagePacket connect(String sender) {
        return new MessagePacket(PacketType.CONNECT, sender, "ALL",
                null, null, 0, null, 0, false);
    }

    public static MessagePacket disconnect(String sender) {
        return new MessagePacket(PacketType.DISCONNECT, sender, "ALL",
                null, null, 0, null, 0, false);
    }

    public static MessagePacket textMessage(String sender, String recipient, String text) {
        return new MessagePacket(PacketType.TEXT_MSG, sender, recipient,
                text, null, 0, null, 0, false);
    }

    public static MessagePacket fileMeta(String sender, String fileName, long fileSize) {
        return new MessagePacket(PacketType.FILE_META, sender, "ALL",
                null, fileName, fileSize, null, 0, false);
    }

    public static MessagePacket fileChunk(String sender, String fileName,
                                          byte[] chunk, int index, boolean isLast) {
        return new MessagePacket(PacketType.FILE_CHUNK, sender, "ALL",
                null, fileName, 0, chunk, index, isLast);
    }

    public PacketType getType()      { return type; }
    public String  getSenderName()   { return senderName; }
    public String  getRecipient()    { return recipient; }
    public String  getTextBody()     { return textBody; }
    public String  getFileName()     { return fileName; }
    public long    getFileSize()     { return fileSize; }
    public int     getChunkIndex()   { return chunkIndex; }
    public boolean isLastChunk()     { return lastChunk; }
    public Instant getTimestamp()    { return timestamp; }
    public byte[]  getPayload()      { return (payload != null) ? payload.clone() : null; }
}
