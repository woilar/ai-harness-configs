package dev.opencodereview;

import java.util.List;
import java.util.UUID;

public final class ScreenshotPromptTest {
    public static void main(String[] args) {
        var note=ReviewComment.capture("Example.java","class Example {}",0,1);
        note.threadID=UUID.randomUUID().toString();
        note.comment="Что показывает скриншот?";
        note.screenshotPath="/private/secret-project-name/screen.png";
        note.screenshotHash="a".repeat(64);
        var queued=new ReviewComment(note);
        String text=ReviewComment.formatBatch(List.of(queued));
        String expected="[OpenCodeReview thread="+note.threadID+" turn="+note.id+"]\n[Screenshot sha256="+note.screenshotHash+"]";
        if(!text.contains(expected)||text.contains(note.screenshotPath))throw new AssertionError("Screenshot addressing or path disclosure");
        queued.screenshotHash="";
        if(queued.samePayload(note)||ReviewComment.formatBatch(List.of(queued)).contains("[Screenshot sha256="))
            throw new AssertionError("Removed attachment must invalidate previous selection");
    }
}
