package com.mycompany.studyhive;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Enumeration;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/**
 * Shared domain models, formatting/network utilities, Base64 protocol helpers,
 * and circular avatar/logo rendering for StudyHive.
 */
public class StudyModels {

    // [MODIFIABLE DEFAULT PORT] Change default port if another local app uses 5000.
    public static final int DEFAULT_PORT = 5000;

    // [MODIFIABLE ANIMAL AVATARS] Animal-only preset list used in the profile avatar picker.
    // REMINDER: If you add/rename an animal here and place image files in src/main/resources/avatars/,
    // ensure the image files are placed inside the project resources folder and match the lowercase name
    // (e.g., "BEAR" -> src/main/resources/avatars/bear.png or .jpg).
    public static final String[] ANIMAL_AVATARS = {"OWL", "FOX", "CAT", "BEAR", "RABBIT", "DEER"};

    /**
     * Types of structured study board items broadcast across the session.
     */
    public enum EntryType {
        NOTE, QUESTION, IMAGE, FILE
    }

    /**
     * Represents a single peer reply attached to a study question.
     */
    public static class ResponseItem {
        public final String author;
        public final String text;
        public final String timestamp;

        /**
         * Creates an immutable question response record.
         */
        public ResponseItem(String author, String text, String timestamp) {
            this.author = author;
            this.text = text;
            this.timestamp = timestamp;
        }
    }

    /**
     * Represents a note, question, image, or file shared on the study board.
     */
    public static class BoardEntry {
        public final String id;
        public final EntryType type;
        public final String author;
        public final String content;
        public final String fileName;
        public final String base64Data;
        public final String timestamp;
        public boolean resolved;
        public final List<ResponseItem> responses = new ArrayList<>();

        /**
         * Creates a board entry with optional file/image payload and resolution state.
         */
        public BoardEntry(String id, EntryType type, String author, String content,
            String fileName, String base64Data, String timestamp, boolean resolved) {
            this.id = id;
            this.type = type;
            this.author = author;
            this.content = content;
            this.fileName = fileName;
            this.base64Data = base64Data;
            this.timestamp = timestamp;
            this.resolved = resolved;
        }
    }

    /**
     * Returns the current local wall-clock time formatted as HH:mm.
     */
    public static String nowTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    /**
     * Formats a non-negative elapsed second count into HH:MM:SS for session timers.
     */
    public static String formatDuration(long totalSeconds) {
        long safe = Math.max(0L, totalSeconds);
        long hours = safe / 3600L;
        long minutes = (safe % 3600L) / 60L;
        long seconds = safe % 60L;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    /**
     * Converts raw byte counts into readable B, KB, or MB labels.
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }

    /**
     * Detects a non-loopback local IPv4 address for hosting LAN sessions, falling back to 127.0.0.1.
     */
    public static String detectLocalIp() {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface iface = ifaces.nextElement();
                if (!iface.isUp() || iface.isLoopback()) continue;
                Enumeration<InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    /**
     * Builds a circular avatar icon from a custom uploaded image ("CUSTOM:<base64>"),
     * a bundled animal image resource, or a drawn animal face.
     */
    public static ImageIcon createAvatarIcon(String avatarSpec, int size) {
        BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        BufferedImage sourceImg = loadAvatarSourceImage(avatarSpec);

        Ellipse2D.Float circle = new Ellipse2D.Float(1, 1, size - 2, size - 2);
        g2.setClip(circle);

        if (sourceImg != null) {
            int w = sourceImg.getWidth();
            int h = sourceImg.getHeight();
            int crop = Math.min(w, h);
            int x = (w - crop) / 2;
            int y = (h - crop) / 2;
            BufferedImage cropped = sourceImg.getSubimage(x, y, crop, crop);
            Image scaled = cropped.getScaledInstance(size, size, Image.SCALE_SMOOTH);
            g2.drawImage(scaled, 0, 0, null);
        } else {
            // [MODIFIABLE ANIMAL ART] Draws the animal face if no image file is found.
            String key = (avatarSpec == null || avatarSpec.isBlank()
                    || !Arrays.asList(ANIMAL_AVATARS).contains(avatarSpec.toUpperCase()))
                    ? "CAT" : avatarSpec.toUpperCase();
            Graphics2D art = (Graphics2D) g2.create();
            art.scale(size / 100.0, size / 100.0);
            drawAnimal(art, key);
            art.dispose();
        }

        g2.setClip(null);
        g2.setColor(new Color(0x3B, 0x23, 0x14));
        g2.setStroke(new BasicStroke(Math.max(1.5f, size / 32f)));
        g2.draw(circle);
        g2.dispose();
        return new ImageIcon(canvas);
    }

    // ---------------------------------------------------------------------
    // Animal avatar artwork, drawn on a 100 x 100 canvas
    // ---------------------------------------------------------------------
    private static final Color INK=new Color(0x3B2314), CREAM=new Color(0xFFF6E9), PINK=new Color(0xE8A39A);
    private static void oval(Graphics2D g,Color c,double cx,double cy,double w,double h){g.setColor(c);g.fill(new Ellipse2D.Double(cx-w/2,cy-h/2,w,h));}
    private static void tilted(Graphics2D g,Color c,double cx,double cy,double w,double h,double deg){Graphics2D t=(Graphics2D)g.create();t.rotate(Math.toRadians(deg),cx,cy);oval(t,c,cx,cy,w,h);t.dispose();}
    private static void poly(Graphics2D g,Color c,double... p){Path2D s=new Path2D.Double();s.moveTo(p[0],p[1]);for(int i=2;i<p.length;i+=2)s.lineTo(p[i],p[i+1]);s.closePath();g.setColor(c);g.fill(s);g.setStroke(new BasicStroke(5,1,1));g.draw(s);}
    private static void line(Graphics2D g,Color c,float w,double... p){g.setColor(c);g.setStroke(new BasicStroke(w,1,1));for(int i=0;i+3<p.length;i+=2)g.draw(new Line2D.Double(p[i],p[i+1],p[i+2],p[i+3]));}
    private static void eyes(Graphics2D g,double y,double dx){for(int s=-1;s<=1;s+=2){oval(g,INK,50+s*dx,y,9,11);oval(g,Color.WHITE,52+s*dx,y-2.5,3.5,3.5);}}
    private static void blush(Graphics2D g,double y,double dx){Color c=new Color(232,120,110,95);oval(g,c,50-dx,y,12,8);oval(g,c,50+dx,y,12,8);}
    private static void mouth(Graphics2D g,double y){g.setColor(INK);g.setStroke(new BasicStroke(2.2f,1,1));g.draw(new Arc2D.Double(42,y-5,8,8,180,180,Arc2D.OPEN));g.draw(new Arc2D.Double(50,y-5,8,8,180,180,Arc2D.OPEN));}
    private static void drawAnimal(Graphics2D g,String k){
        switch(k){
        case "OWL"->{oval(g,new Color(0xF2D9A6),50,50,100,100);Color b=new Color(0x8A5A36);
            poly(g,b,22,40,23,16,42,28);poly(g,b,78,40,77,16,58,28);oval(g,b,50,59,66,70);oval(g,new Color(0xD9B48A),50,80,38,32);
            for(int s=-1;s<=1;s+=2){oval(g,CREAM,50+s*15,47,31,31);oval(g,new Color(0xE9A23B),50+s*15,47,19,19);oval(g,INK,50+s*15,47,12,12);oval(g,Color.WHITE,52.5+s*15,44.5,4,4);}
            poly(g,new Color(0xE08A2E),45,59,55,59,50,68);line(g,b,2.5f,43,77,46,80,50,77,54,80,57,77);}
        case "FOX"->{oval(g,new Color(0xCFE0C8),50,50,100,100);Color o=new Color(0xD9702F);
            poly(g,o,17,52,20,15,46,35);poly(g,o,83,52,80,15,54,35);poly(g,INK,23,32,23,22,33,30);poly(g,INK,77,32,77,22,67,30);
            poly(g,o,17,52,32,33,68,33,83,52,66,74,50,84,34,74);poly(g,CREAM,19,54,38,57,50,68,62,57,81,54,66,74,50,83,34,74);
            eyes(g,50,15);oval(g,INK,50,69,12,9);mouth(g,78);}
        case "CAT"->{oval(g,new Color(0xF3C9BC),50,50,100,100);Color c=new Color(0x9C9189);
            poly(g,c,20,50,22,18,45,33);poly(g,c,80,50,78,18,55,33);poly(g,PINK,26,35,26,26,36,33);poly(g,PINK,74,35,74,26,64,33);
            oval(g,c,50,58,68,58);line(g,new Color(0x6F655F),3.5f,50,32,50,41);line(g,new Color(0x6F655F),3.5f,40,34,42,40);line(g,new Color(0x6F655F),3.5f,60,34,58,40);
            oval(g,CREAM,50,70,32,23);eyes(g,55,15);blush(g,66,24);poly(g,PINK,47,64,53,64,50,67);mouth(g,72);
            for(int s=-1;s<=1;s+=2){line(g,INK,1.4f,50+s*22,69,50+s*39,66);line(g,INK,1.4f,50+s*22,73,50+s*38,76);}}
        case "BEAR"->{oval(g,new Color(0xE7C98F),50,50,100,100);Color b=new Color(0x7A4E30),m=new Color(0xE2BE98);
            for(int s=-1;s<=1;s+=2){oval(g,b,50+s*26,32,27,27);oval(g,m,50+s*26,32,14,14);}
            oval(g,b,50,57,66,62);oval(g,m,50,70,34,27);eyes(g,52,15);blush(g,64,24);oval(g,INK,50,64,13,9);line(g,INK,2.2f,50,68,50,73);mouth(g,76);}
        case "RABBIT"->{oval(g,new Color(0xBFD3DE),50,50,100,100);Color r=new Color(0xF4ECE3);
            for(int s=-1;s<=1;s+=2){tilted(g,r,50+s*15,30,20,52,s*10);tilted(g,PINK,50+s*15,30,9,37,s*10);}
            oval(g,r,50,66,60,52);eyes(g,62,14);blush(g,72,21);poly(g,PINK,47,70,53,70,50,73);mouth(g,78);
            g.setColor(Color.WHITE);g.fill(new RoundRectangle2D.Double(46.5,78,7,7,2,2));line(g,new Color(0xC9BDB2),1f,50,79,50,84);}
        case "DEER"->{oval(g,new Color(0xC9D8B6),50,50,100,100);Color d=new Color(0xB77A47),h=new Color(0x5C3D27);
            for(int s=-1;s<=1;s+=2){line(g,h,5f,50+s*12,37,50+s*18,23,50+s*17,10);line(g,h,4f,50+s*18,23,50+s*30,17);tilted(g,d,50+s*31,43,33,16,-s*22);tilted(g,PINK,50+s*32,43,20,8,-s*22);}
            oval(g,d,50,60,50,60);oval(g,CREAM,50,75,29,24);oval(g,CREAM,43,41,6,6);oval(g,CREAM,52,37,5,5);oval(g,CREAM,58,43,4,4);
            eyes(g,57,13);blush(g,67,19);oval(g,INK,50,71,13,9);mouth(g,80);}
        default->{}
        }
    }

    /**
     * Loads a custom Base64 avatar image or looks up a matching animal image in /avatars/.
     */
    private static BufferedImage loadAvatarSourceImage(String avatarSpec) {
        if (avatarSpec == null || avatarSpec.isBlank()) return null;
        try {
            if (avatarSpec.startsWith("CUSTOM:")) {
                byte[] bytes = Base64.getDecoder().decode(avatarSpec.substring("CUSTOM:".length()));
                return ImageIO.read(new ByteArrayInputStream(bytes));
            }
            // [MODIFIABLE AVATAR RESOURCE PATH] Change "/avatars/" if you store animal images elsewhere.
            // REMINDER: Ensure image files (e.g., owl.png, fox.png, cat.png, bear.png, rabbit.png, deer.png)
            // are placed inside the project resources folder (such as src/main/resources/avatars/) so Maven/NetBeans
            // copies them into the compiled classpath.
            String lower = avatarSpec.toLowerCase();
            for (String ext : new String[]{".png", ".jpg", ".jpeg"}) {
                InputStream stream = StudyModels.class.getResourceAsStream("/avatars/" + lower + ext);
                if (stream != null) {
                    return ImageIO.read(stream);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * Builds the StudyHive brand logo icon from a custom logo image resource,
     * falling back to a clean vintage StudyHive emblem if no image file is bundled.
     */
    public static ImageIcon createStudyHiveLogoIcon(int width, int height) {
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        try {
            // [MODIFIABLE LOGO RESOURCE PATH] Replace with your own StudyHive logo file in resources.
            // REMINDER: Ensure your logo image file (e.g., src/main/resources/logo/studyhive_logo.png)
            // is included inside the project folder and packaged in the build output.
            for (String path : new String[]{"/logo/studyhive_logo.png", "/logo/studyhive_logo.jpg", "/studyhive_logo.png"}) {
                InputStream stream = StudyModels.class.getResourceAsStream(path);
                if (stream != null) {
                    BufferedImage logoImg = ImageIO.read(stream);
                    if (logoImg != null) {
                        double scale = Math.min((double) width / logoImg.getWidth(), (double) height /logoImg.getHeight());
                        int drawW = Math.max(1, (int) (logoImg.getWidth() * scale));
                        int drawH = Math.max(1, (int) (logoImg.getHeight() * scale));
                        int dx = (width - drawW) / 2;
                        int dy = (height - drawH) / 2;
                        g2.drawImage(logoImg.getScaledInstance(drawW, drawH, Image.SCALE_SMOOTH), dx, dy, null);
                        g2.dispose();
                        return new ImageIcon(canvas);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        // Fallback vintage emblem (rounded coffee badge + open book motif)
        int pad = 2;
        g2.setColor(new Color(0x8C, 0x62, 0x39));
        g2.fillRoundRect(pad, pad, width - pad * 2, height - pad * 2, 10, 10);
        g2.setColor(new Color(0x3B, 0x23, 0x14));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(pad, pad, width - pad * 2, height - pad * 2, 10, 10);

        g2.setColor(new Color(0xF5, 0xEE, 0xE4));
        int bookW = Math.max(12, width - 14);
        int bookH = Math.max(10, height - 16);
        int bx = (width - bookW) / 2;
        int by = (height - bookH) / 2;
        g2.fillRoundRect(bx, by, bookW, bookH, 4, 4);
        g2.setColor(new Color(0x3B, 0x23, 0x14));
        g2.drawLine(width / 2, by, width / 2, by + bookH);

        g2.dispose();
        return new ImageIcon(canvas);
    }

    /**
     * Returns a short readable label for an avatar specification.
     */
    public static String avatarDisplayLabel(String avatarSpec) {
        if (avatarSpec == null || avatarSpec.isBlank()) return "CAT";
        if (avatarSpec.startsWith("CUSTOM:")) return "PHOTO";
        return avatarSpec.toUpperCase();
    }

    /**
     * Encodes text fields in UTF-8 Base64 so single-line pipe-delimited frames never break.
     */
    public static String encodeField(String raw) {
        if (raw == null) return "";
        return Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Decodes a UTF-8 Base64 protocol field back into plain text.
     */
    public static String decodeField(String encoded) {
        if (encoded == null || encoded.isEmpty()) return "";
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }
}
