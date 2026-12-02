package dev.opencodereview;

import java.util.ArrayList;
import java.util.List;

/** Frozen local discussion, including work which has not been sent to OpenCode. */
final class DeletedDiscussion {
    ReviewThread thread;
    ArrayList<ReviewComment> queued, transferred, trash;
    private DeletedDiscussion() {} // Gson persistence
    DeletedDiscussion(ReviewThread thread, ReviewService.QueueState state) {
        this.thread = new ReviewThread(thread);
        this.thread.running = this.thread.online = false;
        queued = associated(state.comments);
        transferred = associated(state.lastTransferred);
        trash = associated(state.trash);
    }
    private ArrayList<ReviewComment> associated(List<ReviewComment> notes) {
        var result = new ArrayList<ReviewComment>();
        for (var note : notes) if (thread.id.equals(note.discussionID())) result.add(new ReviewComment(note));
        return result;
    }
    boolean valid() {
        if (thread == null || thread.id == null || thread.id.isBlank() || thread.root == null ||
            thread.turns == null || thread.turns.size() > 100 || thread.turns.contains(null) ||
            queued == null || transferred == null || trash == null) return false;
        return List.of(queued, transferred, trash).stream().flatMap(List::stream)
            .allMatch(n -> n != null && n.threadID != null && thread.id.equals(n.discussionID()) && n.documentSnapshot != null);
    }
}
