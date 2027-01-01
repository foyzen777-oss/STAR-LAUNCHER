import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

public class StarIcon {
    public static void main(String[] args)throws Exception{
        BufferedImage im=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,0,new Color(0x2d314e),240,240,new Color(0x0c0e18)));
        g.fillRoundRect(0,0,256,256,61,61);
        g.translate(26,28);g.scale(4,4);
        Path2D.Float p=new Path2D.Float();
        p.moveTo(22,1);p.curveTo(25,18,27,21,45,24);p.curveTo(28,27,25,30,22,48);
        p.curveTo(19,31,16,27,0,25);p.curveTo(16,21,19,18,22,1);
        g.setPaint(new GradientPaint(20,0,new Color(0xffed96),28,48,new Color(0xffac2a)));g.fill(p);
        g.setColor(new Color(0xfff6bf));
        g.fillPolygon(new int[]{42,45,52,45,42,40,32,40},new int[]{0,8,10,12,20,12,10,8},8);
        g.dispose();
        File png=new File("icon.png");ImageIO.write(im,"png",png);
        byte[] bytes=Files.readAllBytes(png.toPath());
        ByteBuffer b=ByteBuffer.allocate(bytes.length+22).order(ByteOrder.LITTLE_ENDIAN);
        b.putShort((short)0).putShort((short)1).putShort((short)1).putInt(0).putShort((short)1).putShort((short)32).putInt(bytes.length).putInt(22).put(bytes);
        Files.write(Path.of("icon.ico"),b.array());
    }
}
