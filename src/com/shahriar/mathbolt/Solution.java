package com.shahriar.mathbolt;
import java.util.*;
/** Result of any solve attempt. Status is honest: VERIFIED only when an
 *  independent check actually passed. */
public class Solution {
    public enum Status { VERIFIED, UNVERIFIED, UNCERTAIN, UNSUPPORTED, CONFLICT }
    public String subject = "math";      // math | physics | chemistry
    public String title = "";
    public String answer = "";
    public List<String> steps = new ArrayList<>();
    public Status status = Status.UNVERIFIED;
    public String note = "";             // verification note shown to user
    public double numericAnswer = Double.NaN; // for cross-checks when single number
    public Solution() {}
    public Solution(String subject, String title) { this.subject = subject; this.title = title; }
    public Solution step(String s) { steps.add(s); return this; }
    public String statusLabel(boolean bn) {
        switch (status) {
            case VERIFIED: return bn ? "✓ যাচাইকৃত (Verified)" : "✓ Verified";
            case UNVERIFIED: return bn ? "⚠ যাচাই করা যায়নি (Unverified)" : "⚠ Unverified";
            case UNCERTAIN: return bn ? "? ইনপুট অনিশ্চিত — নিশ্চিত করুন" : "? Uncertain input — please confirm";
            case CONFLICT: return bn ? "✗ দুই পদ্ধতির উত্তর মেলেনি" : "✗ Methods disagree";
            default: return bn ? "এই ধরনের অঙ্ক এখনো অফলাইনে সমর্থিত নয়" : "Not supported offline yet";
        }
    }
    public String toText(boolean bn) {
        StringBuilder b = new StringBuilder();
        if (!title.isEmpty()) b.append(title).append("\n");
        for (String s : steps) b.append(s).append("\n");
        if (!answer.isEmpty()) b.append(bn ? "উত্তর: " : "Answer: ").append(answer).append("\n");
        b.append(statusLabel(bn));
        if (!note.isEmpty()) b.append("\n").append(note);
        return b.toString();
    }
}
