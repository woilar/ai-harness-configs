package dev.opencodereview;

import javax.swing.*;
import java.awt.datatransfer.*;
import java.awt.image.BufferedImage;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

public final class ImagePasteTest {
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var field=new JTextArea();var saved=new AtomicReference<ImagePaste.Attachment>();
            ImagePaste.install(field,img->{saved.set(img);return null;},msg->{});
            var image=new BufferedImage(3,2,BufferedImage.TYPE_INT_ARGB);image.setRGB(1,1,0xff12ab34);
            var clip=new Transferable(){
                public DataFlavor[] getTransferDataFlavors(){return new DataFlavor[]{DataFlavor.imageFlavor,DataFlavor.stringFlavor};}
                public boolean isDataFlavorSupported(DataFlavor f){return f.equals(DataFlavor.imageFlavor)||f.equals(DataFlavor.stringFlavor);}
                public Object getTransferData(DataFlavor f){return f.equals(DataFlavor.imageFlavor)?image:"fallback";}
            };
            var handler=field.getTransferHandler();
            if(!handler.importData(new TransferHandler.TransferSupport(field,clip))||saved.get()==null||field.getText().isBlank())throw new AssertionError("missing image or caption");
            try{
                var decoded=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(Base64.getDecoder().decode(saved.get().data())));
                if(decoded.getRGB(1,1)!=image.getRGB(1,1))throw new AssertionError("pixel changed");
            }catch(java.io.IOException e){throw new AssertionError(e);}
            field.selectAll();handler.importData(new TransferHandler.TransferSupport(field,new StringSelection("вопрос")));
            if(!field.getText().equals("вопрос"))throw new AssertionError("text paste broken");
            handler.importData(field,clip);
            if(!field.getText().equals("вопрос"))throw new AssertionError("image paste replaced user text");
        });
    }
}
