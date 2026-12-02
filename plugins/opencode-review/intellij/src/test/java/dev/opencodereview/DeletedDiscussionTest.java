package dev.opencodereview;

import java.util.*;

public final class DeletedDiscussionTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args) {
        var service=ReviewQueueRestartTest.service();
        var state=new ReviewService.QueueState();
        for(int i=0;i<4;i++){
            var t=new ReviewThread();t.root=ReviewQueueRestartTest.note();t.id=t.root.id;
            t.sessionID="session";t.replyDraft="draft\n👋";t.root.comment="original 👋";
            var turn=new ReviewThread.Turn();turn.id="turn";turn.text="ask";turn.answer="one\ntwo 👋";turn.readAnswerHash=BridgeClient.hash("");
            t.turns.add(turn);state.threads.add(t);
            var reply=new ReviewComment(t.root);reply.threadID=t.id;reply.id="reply"+i;reply.comment="queued\n👋";state.comments.add(reply);
        }
        service.loadState(state);
        for(var t:state.threads)service.resolveThread(t.id);
        service=ReviewQueueRestartTest.restart(service);
        String first=state.threads.getFirst().id,last=state.threads.getLast().id;
        check(service.deletedThreads().size()==3&&service.deletedThreads().getFirst().id().equals(last),"newest three survive XML restart");
        check(service.restoreDiscussion(first)!=null,"evicted discussion remains deleted");
        service.setPending(ReviewQueueRestartTest.transfer(state.comments.getLast()));
        check(service.restoreDiscussion(last)!=null&&service.deletedThreads().size()==3,"pending transfer leaves bin intact");
        service.setPending(null);
        check(service.restoreDiscussion(last)==null,"restore selected discussion");
        var t=service.thread(last);
        check(t.replyDraft.equals("draft\n👋")&&t.root.comment.equals("original 👋")&&t.sessionID.equals("session"),"draft, root and recipient preserved");
        check(t.turns.getFirst().answer.equals("one\ntwo 👋")&&t.hasUnreadAnswer(),"full transcript and read marker");
        check(service.snapshot().size()==1&&service.snapshot().getFirst().id.equals("reply3")&&service.snapshot().getFirst().comment.equals("queued\n👋"),"same queued reply without sending");
        check(service.restoreDiscussion(last)!=null,"double restore cannot duplicate");
        service=ReviewQueueRestartTest.restart(service);
        check(service.thread(last)!=null&&service.deletedThreads().size()==2&&service.pending()==null,"restore survives restart");
    }
}
