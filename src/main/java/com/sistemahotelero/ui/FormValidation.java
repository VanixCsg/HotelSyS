package com.sistemahotelero.ui;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Inline field validation shared by modal forms in the hotel modules. */
public final class FormValidation {
    private record Entry(JComponent control, String label, JLabel feedback, Border normalBorder) {}
    private final List<Entry> entries = new ArrayList<>();
    private boolean attempted;

    private FormValidation(JComponent root) { collect(root); }

    public static FormValidation attach(JComponent root) { return new FormValidation(root); }

    private void collect(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JComponent control
                    && control.getClientProperty("hotelsys.fieldLabel") instanceof String label
                    && control.getClientProperty("hotelsys.fieldFeedback") instanceof JLabel feedback) {
                Border normal = control instanceof JTextComponent text ? text.getBorder() : null;
                Entry entry = new Entry(control, label, feedback, normal);
                entries.add(entry);
                if (control instanceof JTextComponent text) text.getDocument().addDocumentListener(new DocumentListener() {
                    private void changed() { control.putClientProperty("hotelsys.validationTouched", Boolean.TRUE); if (attempted || Boolean.TRUE.equals(control.getClientProperty("hotelsys.validationTouched"))) validate(entry, true); }
                    @Override public void insertUpdate(DocumentEvent event) { changed(); }
                    @Override public void removeUpdate(DocumentEvent event) { changed(); }
                    @Override public void changedUpdate(DocumentEvent event) { changed(); }
                });
                if (control instanceof JComboBox<?> combo) combo.addActionListener(event -> {
                    { control.putClientProperty("hotelsys.validationTouched", Boolean.TRUE); if (attempted || Boolean.TRUE.equals(control.getClientProperty("hotelsys.validationTouched"))) validate(entry, true); }
                });
                if(control instanceof JSpinner spinner){
                    spinner.addChangeListener(event->{control.putClientProperty("hotelsys.validationTouched",Boolean.TRUE);if(attempted||Boolean.TRUE.equals(control.getClientProperty("hotelsys.validationTouched"))){validate(entry,true);validateDateRelation();}});
                    if(spinner.getEditor() instanceof JSpinner.DefaultEditor editor)editor.getTextField().getDocument().addDocumentListener(new DocumentListener(){
                        private void changed(){control.putClientProperty("hotelsys.validationTouched",Boolean.TRUE);if(attempted||Boolean.TRUE.equals(control.getClientProperty("hotelsys.validationTouched")))javax.swing.SwingUtilities.invokeLater(()->validate(entry,true));}
                        @Override public void insertUpdate(DocumentEvent event){changed();}@Override public void removeUpdate(DocumentEvent event){changed();}@Override public void changedUpdate(DocumentEvent event){changed();}
                    });
                }
            }
            if (component instanceof Container child) collect(child);
        }
    }

    public boolean validateVisible() {
        attempted = true;
        JComponent firstInvalid = null;
        for (Entry entry : entries) {
            if (!entry.control().isShowing()) continue;
            String problem = problem(entry);
            render(entry, problem);
            if (firstInvalid == null && !problem.isEmpty()) firstInvalid = entry.control();
        }
        if(firstInvalid==null){Entry invalid=validateDatePair("entrada","salida",true);if(invalid==null)invalid=validateDatePair("desde","hasta",false);if(invalid!=null)firstInvalid=invalid.control();}
        if (firstInvalid != null) firstInvalid.requestFocusInWindow();
        return firstInvalid == null;
    }

    public boolean showBusinessError(String message){
        attempted=true;String text=message==null?"Revisa los datos ingresados.":message;String normalized=text.toLowerCase(Locale.ROOT);Entry target=null;
        for(Entry entry:entries){
            String label=entry.label().toLowerCase(Locale.ROOT);
            boolean customerProblem=label.equals("cliente")&&(normalized.contains("cliente")||normalized.contains("huésped")||normalized.contains("reserva activa"));
            boolean roomProblem=label.equals("habitación")&&(normalized.contains("habitación")||normalized.contains("disponible")||normalized.contains("ocupada"));
            boolean guestProblem=label.contains("huéspedes")&&(normalized.contains("huésped")||normalized.contains("capacidad")||normalized.contains("ocupación"));
            boolean dateProblem=(label.equals("entrada")&&(normalized.contains("entrada")||normalized.contains("fecha")))
                    ||(label.equals("salida")&&(normalized.contains("salida")||normalized.contains("posterior")));
            boolean matches=customerProblem||roomProblem||guestProblem||dateProblem
                    ||normalized.contains("descuento")&&label.contains("descuento")
                    ||normalized.contains("observaciones")&&label.contains("observaciones")
                    ||normalized.contains("servicio")&&label.contains("servicio")
                    ||normalized.contains("precio")&&label.contains("precio")
                    ||normalized.contains("tarjeta")&&label.contains("tarjeta")
                    ||normalized.contains("titular")&&label.contains("titular")
                    ||normalized.contains("vencimiento")&&label.contains("vencimiento")
                    ||normalized.contains("autorización")&&label.contains("autorización")
                    ||normalized.contains("referencia")&&label.contains("referencia")
                    ||normalized.contains("efectivo")&&label.contains("efectivo")
                    ||normalized.contains("correo")&&label.contains("correo")
                    ||normalized.contains("usuario")&&label.contains("usuario");
            if(matches&&entry.control().isShowing()){target=entry;break;}
        }
        if(target==null)return false;
        render(target,text);target.control().requestFocusInWindow();return true;
    }

    private void validate(Entry entry, boolean render) {
        if (!entry.control().isShowing()) return;
        String problem = problem(entry);
        if (render) render(entry, problem);
    }

    private void validateDateRelation(){
        validateDatePair("entrada","salida",true);validateDatePair("desde","hasta",false);
    }

    private Entry validateDatePair(String startLabel,String endLabel,boolean strict){
        Entry startEntry=null,endEntry=null;for(Entry entry:entries){String label=entry.label().toLowerCase(Locale.ROOT);if(entry.control() instanceof JSpinner&&label.equals(startLabel))startEntry=entry;if(entry.control() instanceof JSpinner&&label.equals(endLabel))endEntry=entry;}
        if(startEntry==null||endEntry==null||!startEntry.control().isShowing()||!endEntry.control().isShowing())return null;
        try{java.time.LocalDate start=spinnerDate((JSpinner)startEntry.control()),end=spinnerDate((JSpinner)endEntry.control());
            if(strict&&start.isBefore(java.time.LocalDate.now())){
                render(startEntry,"La entrada no puede ser anterior a hoy.");render(endEntry,"");return startEntry;
            }
            if(strict&&!end.isAfter(start)){
                render(startEntry,"");render(endEntry,"La salida debe ser posterior a la entrada.");return endEntry;
            }
            if(!strict&&end.isBefore(start)){
                render(startEntry,"");render(endEntry,"Hasta debe ser igual o posterior a Desde.");return endEntry;
            }
            render(startEntry,"");render(endEntry,"");return null;
        }catch(RuntimeException ignored){return null;}
    }

    private void render(Entry entry, String problem) {
        entry.feedback().setText(problem.isEmpty() ? " " : problem);
        entry.feedback().setForeground(problem.isEmpty() ? HotelTheme.MUTED : HotelTheme.DANGER);
        entry.control().putClientProperty("hotelsys.validationError",!problem.isEmpty());
        if (entry.control() instanceof JTextComponent text) {
            Color edge = problem.isEmpty() ? (text.hasFocus() ? HotelTheme.PRIMARY : HotelTheme.BORDER) : HotelTheme.DANGER;
            text.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                    javax.swing.BorderFactory.createLineBorder(edge), javax.swing.BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        } else if(entry.control() instanceof JComboBox<?> combo){
            combo.setBorder(javax.swing.BorderFactory.createLineBorder(problem.isEmpty()?HotelTheme.BORDER:HotelTheme.DANGER));
        } else if(entry.control() instanceof DatePickerField picker){
            picker.setBorder(javax.swing.BorderFactory.createLineBorder(problem.isEmpty()?HotelTheme.BORDER:HotelTheme.DANGER));
        } else if(entry.control() instanceof JSpinner spinner&&spinner.getEditor() instanceof JSpinner.DefaultEditor editor){
            Color edge=problem.isEmpty()?HotelTheme.BORDER:HotelTheme.DANGER;
            editor.getTextField().putClientProperty("hotelsys.validationError",!problem.isEmpty());
            editor.getTextField().setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(edge),javax.swing.BorderFactory.createEmptyBorder(4,8,4,8)));
        }
    }

    private String problem(Entry entry) {
        String label = entry.label().toLowerCase(Locale.ROOT);
        JComponent control = entry.control();
        Object requiredOverride=control.getClientProperty("hotelsys.requiredOverride");
        boolean required=requiredOverride instanceof Boolean flag?flag:required(label);
        if(control instanceof com.sistemahotelero.ui.DatePickerField picker){
            if(picker.getDate()==null)return required?"Selecciona una fecha en el calendario.":"";
            return picker.getDate().isBefore(java.time.LocalDate.now())?"La fecha programada no puede ser anterior a hoy.":"";
        }
        if (control instanceof JComboBox<?> combo) {
            return required && combo.getSelectedItem() == null ? "Selecciona una opción." : "";
        }
        if (control instanceof JSpinner spinner) {
            if(spinner.getEditor() instanceof JSpinner.DefaultEditor editor){
                String normalized=label.trim();
                // SpinnerNumberModel conserva el último valor numérico si se borra el editor.
                // Comprueba el texto antes de commitEdit para que un campo requerido vacío no pase.
                if(normalized.contains("huéspedes")&&editor.getTextField().getText().trim().isEmpty())
                    return "Ingresa la cantidad de huéspedes para continuar.";
                try{editor.getTextField().commitEdit();}
                catch(java.text.ParseException ex){return spinnerInputProblem(spinner,editor, label);}
                catch(IllegalArgumentException ex){return spinnerInputProblem(spinner,editor,label);}
            }
            String normalized=label.trim();
            if((normalized.equals("entrada")||normalized.equals("salida"))&&spinnerDate(spinner).isBefore(java.time.LocalDate.now()))return "La fecha no puede ser anterior a hoy.";
            if(normalized.contains("huéspedes")&&spinner.getModel() instanceof javax.swing.SpinnerNumberModel model){
                int count=((Number)spinner.getValue()).intValue();
                int minimum=((Number)model.getMinimum()).intValue();
                int maximum=((Number)model.getMaximum()).intValue();
                if(count<minimum)return "Este tipo de habitación requiere un mínimo de "+minimum+" huéspedes.";
                if(count>maximum)return "La capacidad máxima de esta habitación es de "+maximum+" huéspedes. Reduce la cantidad para continuar.";
            }
            return "";
        }
        if (control instanceof JPasswordField password) {
            char[] value = password.getPassword();
            try {
                if (value.length == 0 && !required) return "";
                if (value.length == 0) return "Este campo es obligatorio.";
                String passwordProblem = com.sistemahotelero.service.PasswordPolicy.problem(value);
                return passwordProblem == null ? "" : passwordProblem;
            } finally { java.util.Arrays.fill(value, '\0'); }
        }
        if (control instanceof JTextArea area) {
            String value=area.getText().trim();
            if(value.isEmpty()&&required)return "Este campo es obligatorio.";
            int max=control.getClientProperty("hotelsys.maxLength") instanceof Integer n?n:label.contains("observaciones")?500:255;
            return area.getText().length() > max ? "Máximo " + max + " caracteres." : "";
        }
        if (!(control instanceof JTextField field)) return "";
        String value = field.getText().trim();
        if (value.isEmpty()) return required ? "Este campo es obligatorio." : "";
        int configuredMax=control.getClientProperty("hotelsys.maxLength") instanceof Integer n?n:0;
        if(configuredMax>0&&value.length()>configuredMax)return "Máximo "+configuredMax+" caracteres.";
        if(label.equals("número")||label.contains("capacidad")||label.contains("huéspedes")){
            if(!value.matches("[1-9][0-9]*"))return "Ingresa un número entero positivo.";
            if(label.contains("capacidad")&&Integer.parseInt(value)>20)return "La capacidad máxima es 20.";
            if(label.contains("huéspedes")&&Integer.parseInt(value)>6)return "El máximo es 6 huéspedes.";
            return "";
        }
        if (label.contains("nombre de usuario")) {
            if(!value.matches("[A-Za-z0-9._-]{4,20}"))return "Usa 4–20 letras, números, punto, guion o guion bajo.";
            Object existing=field.getClientProperty("hotelsys.currentUsername");
            return existing instanceof String old&&!old.equals(value)&&Boolean.TRUE.equals(field.getClientProperty("hotelsys.usernameDuplicate"))?"Ese usuario ya está registrado.":"";
        }
        if (label.contains("nombre completo")) return value.matches("[\\p{L} '-]{2,50}") ? "" : "Ingresa de 2 a 50 letras.";
        if (label.equals("correo") || label.contains("correo electrónico")) {
            int max=configuredMax>0?configuredMax:80;
            if (value.length() > max) return "Máximo "+max+" caracteres.";
            return value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") ? "" : "Ingresa un correo válido.";
        }
        if(label.contains("teléfono")||label.contains("telefono"))return value.matches("[+0-9() .-]{7,40}")?"":"Ingresa un teléfono válido (7 a 40 caracteres).";
        if (label.contains("nombre del servicio")) return value.matches("[\\p{L} ]{2,80}") ? "" : "Usa de 2 a 80 letras y espacios.";
        if(label.equals("valor")){
            if(!value.matches("\\d{1,12}(?:\\.\\d{1,4})?"))return "Ingresa un valor no negativo con hasta 4 decimales.";
            return "";
        }
        if (label.contains("titular")) return value.matches("[\\p{L} .'-]{2,50}") ? "" : "Ingresa un titular válido.";
        if (label.contains("tarjeta")) return value.matches("\\d{16}") ? "" : "Ingresa los 16 dígitos de la tarjeta.";
        if (label.contains("vencimiento")) {
            if (!value.matches("(0[1-9]|1[0-2])/\\d{2}")) return "Usa el formato MM/AA.";
            int month = Integer.parseInt(value.substring(0, 2));
            int year = 2000 + Integer.parseInt(value.substring(3));
            java.time.YearMonth expiry = java.time.YearMonth.of(year, month);
            return expiry.isBefore(java.time.YearMonth.now()) ? "La tarjeta está vencida." : "";
        }
        if (label.contains("autorización")) return value.matches("[A-Za-z0-9]{3,12}") ? "" : "Usa de 3 a 12 letras o números.";
        if (label.contains("referencia de transferencia")) return value.matches("[A-Za-z0-9-]{4,20}") ? "" : "Usa de 4 a 20 letras, números o guiones.";
        if (label.contains("descripción")||label.contains("observaciones")) {int max=label.contains("observaciones")?500:255;return value.length()>max?"Máximo "+max+" caracteres.":"";}
        if (label.contains("descuento") || label.contains("precio") || label.contains("efectivo recibido")) {
            if (!value.matches("\\d{1,8}(?:\\.\\d{1,2})?")) return "Usa un monto positivo con hasta 2 decimales.";
            java.math.BigDecimal amount = new java.math.BigDecimal(value);
            if (label.contains("descuento")) return amount.signum() < 0 ? "El descuento no puede ser negativo." : "";
            return amount.signum() <= 0 ? "El monto debe ser mayor que cero." : "";
        }
        if(label.contains("costo estimado")||label.contains("costo real")){
            if(!value.matches("\\d{1,10}(?:\\.\\d{1,2})?"))return "Ingresa un importe igual o mayor que cero con hasta dos decimales.";
            return "";
        }
        return value.length() > 255 ? "Máximo 255 caracteres." : "";
    }

    private static String spinnerInputProblem(JSpinner spinner,JSpinner.DefaultEditor editor,String label){
        if(label.toLowerCase(Locale.ROOT).contains("huéspedes")&&spinner.getModel() instanceof javax.swing.SpinnerNumberModel model){
            String raw=editor.getTextField().getText().trim();
            if(raw.matches("-?\\d+")){
                java.math.BigInteger count=new java.math.BigInteger(raw);
                java.math.BigInteger minimum=java.math.BigInteger.valueOf(((Number)model.getMinimum()).longValue());
                java.math.BigInteger maximum=java.math.BigInteger.valueOf(((Number)model.getMaximum()).longValue());
                if(count.compareTo(minimum)<0)return "Este tipo de habitación requiere un mínimo de "+minimum+" huéspedes.";
                if(count.compareTo(maximum)>0)return "La capacidad máxima de esta habitación es de "+maximum+" huéspedes. Reduce la cantidad para continuar.";
            }
            return "Ingresa una cantidad válida de huéspedes.";
        }
        return "Ingresa una fecha válida en formato dd/MM/aaaa.";
    }

    public static boolean isRequiredLabel(String label) { return required(label); }

    private static boolean required(String label) {
        if (label.contains("opcional")) return false;
        return label.contains("nombre de usuario") || label.contains("nombre completo")
                || label.contains("nombre del servicio") || label.contains("precio")
                || label.contains("descuento")
                || label.contains("contraseña")
                || label.equals("cliente") || label.equals("habitación") || label.equals("entrada")
                || label.equals("salida") || label.equals("huéspedes") || label.contains("método de pago")
                || label.equals("reserva") || label.equals("reserva activa") || label.equals("servicio") || label.equals("cantidad")
                || label.contains("reserva con saldo") || label.contains("número de tarjeta")
                || label.equals("titular") || label.contains("vencimiento") || label.contains("autorización")
                || label.contains("efectivo recibido") || label.contains("referencia de transferencia")
                || label.equals("rol") || label.contains("cuenta bancaria")
                || label.equals("desde") || label.equals("hasta")
                || label.equals("tipo") || label.equals("estado") || label.equals("número") || label.contains("capacidad")
                || label.equals("nombre") || label.contains("ubicación") || label.contains("activo")
                || label.contains("tipo de trabajo") || label.contains("especialidad") || label.contains("prioridad")
                || label.contains("nivel de riesgo") || label.contains("tipo de plan") || label.contains("frecuencia")
                || label.contains("solicitud") || label.contains("método de trabajo") || label.contains("trabajo realizado")
                || label.equals("parámetro") || label.equals("valor") || label.equals("unidad")
                || (label.contains("contraseña")&&!label.contains("opcional"));
    }

    private static java.time.LocalDate spinnerDate(JSpinner spinner){return ((java.util.Date)spinner.getValue()).toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();}
}
