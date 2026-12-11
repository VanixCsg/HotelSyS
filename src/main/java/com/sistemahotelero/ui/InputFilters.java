package com.sistemahotelero.ui;

import javax.swing.text.JTextComponent;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.util.regex.Pattern;

/** Shared keystroke filters for form fields. Validation on save remains mandatory. */
public final class InputFilters {
    private InputFilters() {}

    public static void install(JTextComponent field, String allowedCharacters, int maxLength) {
        Pattern allowed = Pattern.compile(allowedCharacters);
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                    throws BadLocationException {
                replace(fb, offset, 0, text, attrs);
            }

            @Override public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String inserted = text == null ? "" : text;
                String prefix = current.substring(0, offset);
                String suffix = current.substring(offset + length);
                StringBuilder accepted = new StringBuilder();
                for (int index = 0; index < inserted.length();) {
                    int codePoint = inserted.codePointAt(index);
                    String character = new String(Character.toChars(codePoint));
                    String candidate = prefix + accepted + character + suffix;
                    if (candidate.codePointCount(0, candidate.length()) <= maxLength
                            && allowed.matcher(candidate).matches()) {
                        accepted.append(character);
                    }
                    index += Character.charCount(codePoint);
                }
                fb.replace(offset, length, accepted.toString(), attrs);
            }
        });
    }
}
