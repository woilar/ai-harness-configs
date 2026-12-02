package dev.opencodereview;

import com.intellij.openapi.application.WriteIntentReadAction;
import com.intellij.util.ui.JBUI;
import javax.swing.*;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.event.*;
import java.util.*;

/** Project-owned windows outlive editor inlays and follow the same live thread model. */
final class DetachedThreads {
    private record View(JDialog window, ThreadCard card) {}
    private final Map<String, View> views = new HashMap<>();
    private final ReviewService service;
    DetachedThreads(ReviewService service) { this.service=service; }
    boolean contains(String id) { return views.containsKey(id); }
    boolean focus(String id) {
        var view=views.get(id);
        if(view==null)return false;
        view.window.toFront();view.window.requestFocus();return true;
    }
    void open(String id, Component owner) {
        if(focus(id))return;
        var thread=service.thread(id);
        if(thread==null)return;
        var window=new JDialog(SwingUtilities.getWindowAncestor(owner),thread.root.shortLocation(),Dialog.ModalityType.MODELESS);
        window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        var card=new ThreadCard(service,thread);
        card.asDetached();
        window.setContentPane(card);
        window.setSize(JBUI.size(700,540));
        window.setLocationRelativeTo(owner);
        window.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) {
                WriteIntentReadAction.run(()->service.pinThread(id));
            }
        });
        views.put(id,new View(window,card));
        window.setVisible(true);
    }
    void refresh() {
        for(String id:List.copyOf(views.keySet())) {
            var thread=service.thread(id);
            if(thread==null)close(id);
            else views.get(id).card.update(thread);
        }
    }
    void close(String id) {
        var view=views.remove(id);
        if(view!=null)view.window.dispose();
    }
    void closeAll(){for(String id:List.copyOf(views.keySet()))close(id);}
}
