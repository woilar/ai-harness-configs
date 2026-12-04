package dev.opencodereview;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.event.InputEvent;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Base64;
import java.util.function.Consumer;
import java.util.function.Function;

/** Leave plain text, cut/copy and drag operations to Swing's original transfer handler. */
final class ImagePaste {
    record Attachment(String data,String hash) {}
    static Attachment encode(Image image)throws Exception{
        int w=image.getWidth(null),h=image.getHeight(null);
        if(w<=0||h<=0||(long)w*h>12000000)throw new IOException("Изображение должно быть не больше 12 мегапикселей.");
        BufferedImage png=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics=png.createGraphics();
        try{if(!graphics.drawImage(image,0,0,null))throw new IOException("Изображение ещё не загружено.");}
        finally{graphics.dispose();}
        var out=new ByteArrayOutputStream();
        if(!ImageIO.write(png,"png",out)||out.size()>2097152)throw new IOException("Скриншот в PNG превышает 2 МиБ. Обрежь его или выбери JPEG через «+ фото».");
        byte[] bytes=out.toByteArray();
        return new Attachment(Base64.getEncoder().encodeToString(bytes),java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)));
    }
    static void install(JTextArea field,Function<Attachment,String> attach,Consumer<String> feedback){
        var original=field.getTransferHandler();
        field.setTransferHandler(new TransferHandler(){
            private boolean image(DataFlavor[] formats){return java.util.Arrays.asList(formats).contains(DataFlavor.imageFlavor);}
            private boolean paste(Transferable value){
                try{
                    var attachment=encode((Image)value.getTransferData(DataFlavor.imageFlavor));
                    String error=attach.apply(attachment);
                    if(error!=null){feedback.accept(error);return false;}
                    if(field.getText().isBlank())field.setText("Посмотри на изображение.");
                    feedback.accept("Изображение прикреплено.");return true;
                }catch(Exception e){feedback.accept("Не удалось вставить изображение: "+e.getMessage());return false;}
            }
            public boolean canImport(TransferSupport s){return !s.isDrop()&&image(s.getDataFlavors())||original.canImport(s);}
            public boolean importData(TransferSupport s){return !s.isDrop()&&image(s.getDataFlavors())?paste(s.getTransferable()):original.importData(s);}
            public boolean canImport(JComponent c,DataFlavor[] f){return image(f)||original.canImport(c,f);}
            public boolean importData(JComponent c,Transferable t){return t.isDataFlavorSupported(DataFlavor.imageFlavor)?paste(t):original.importData(c,t);}
            public void exportToClipboard(JComponent c,Clipboard b,int action){original.exportToClipboard(c,b,action);}
            public void exportAsDrag(JComponent c,InputEvent e,int action){original.exportAsDrag(c,e,action);}
            public int getSourceActions(JComponent c){return original.getSourceActions(c);}
        });
    }
}
