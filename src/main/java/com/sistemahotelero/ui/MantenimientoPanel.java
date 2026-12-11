package com.sistemahotelero.ui;

import com.sistemahotelero.dao.MantenimientoDao;
import com.sistemahotelero.model.Usuario;
import com.sistemahotelero.security.RolePermissions;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.ListSelectionEvent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Vista de órdenes preventivas/correctivas para personal e instalaciones del hotel. */
public final class MantenimientoPanel {
    private static final String[] ESPECIALIDADES={"Limpieza","Pintura","Plomería","Electricidad","Carpintería","Piscina","Climatización","Jardinería","Albañilería","General"};
    private static final String[] TIPOS={"Limpieza profunda","Pintura","Reparación","Inspección","Mantenimiento de piscina","Mantenimiento de equipo","Otro"};
    private static final String[] PRIORIDADES={"BAJA","MEDIA","ALTA","CRITICA"};
    private static final String[] RIESGOS={"BAJO","MEDIO","ALTO","CRITICO"};
    private static final String[] FRECUENCIAS={"NO_APLICA","DIARIA","SEMANAL","MENSUAL","TRIMESTRAL","SEMESTRAL","ANUAL"};
    private static final MantenimientoDao DAO=new MantenimientoDao();

    private final Usuario user;
    private final boolean admin;
    private final boolean viewAll;
    private final boolean canEdit;
    private final JPanel root=new JPanel(new BorderLayout(12,12));
    private final DefaultTableModel model=new DefaultTableModel(new Object[]{"ID","Tipo","Activo","Ubicación","Responsable","Prioridad","Riesgo","Crítica","Programada","Inicio","Fin","Próxima","Estado","Costo real"},0){@Override public boolean isCellEditable(int r,int c){return false;}};
    private final JTable table=new JTable(model);
    private final List<JButton> selectionButtons=new ArrayList<>();
    private final JTextField search=HotelTheme.createTextField();
    private final JComboBox<String> status=new JComboBox<>(new String[]{"Todos","REPORTADA","PROGRAMADA","ASIGNADA","EN_PROCESO","EN_ESPERA","CERRADA","CANCELADA"});
    private final JLabel message=new JLabel(" ");

    private MantenimientoPanel(Usuario user){this.user=user;this.admin=user.tieneRol("Administrador");this.viewAll=admin||user.tieneRol("Supervisor");this.canEdit=RolePermissions.canPerform(user,RolePermissions.Module.MANTENIMIENTO,RolePermissions.Action.EDIT);}

    public static JPanel create(Usuario user) throws SQLException {
        RolePermissions.requirePermission(user,RolePermissions.Module.MANTENIMIENTO,RolePermissions.Action.VIEW);
        MantenimientoPanel view=new MantenimientoPanel(user);view.build();view.reload();return view.root;
    }

    private void build(){
        root.setBackground(HotelTheme.BACKGROUND);
        compactCombo(status);
        JPanel heading=new JPanel(new BorderLayout(8,8));heading.setOpaque(false);
        JPanel title=new JPanel(new GridLayout(0,1,0,3));title.setOpaque(false);
        JLabel h=new JLabel("Mantenimiento de instalaciones");h.setFont(HotelTheme.HEADLINE);h.setForeground(HotelTheme.TEXT);
        JLabel sub=new JLabel("Solicitudes, tareas preventivas y seguimiento de trabajos en áreas y equipos interiores o exteriores.");sub.setFont(HotelTheme.BODY);sub.setForeground(HotelTheme.MUTED);
        title.add(h);title.add(sub);heading.add(title,BorderLayout.CENTER);
        JPanel topActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));topActions.setOpaque(false);
        JButton refresh=compactButton("Actualizar",0);refresh.addActionListener(e->reload());topActions.add(refresh);
        JButton request=compactButton("Nueva solicitud",1);request.setVisible(RolePermissions.canPerform(user,RolePermissions.Module.MANTENIMIENTO,RolePermissions.Action.CREATE));request.addActionListener(e->newOrder());topActions.add(request);
        JButton asset=compactButton("Nuevo activo",0);asset.setVisible(admin);asset.addActionListener(e->newAsset());topActions.add(asset);
        JButton staff=compactButton("Nuevo profesional",0);staff.setVisible(admin);staff.addActionListener(e->newProfessional());topActions.add(staff);
        heading.add(topActions,BorderLayout.SOUTH);root.add(heading,BorderLayout.NORTH);

        JPanel filters=new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));filters.setOpaque(false);
        search.setToolTipText("Buscar por activo, ubicación, descripción o responsable");search.setColumns(22);
        JButton apply=compactButton("Filtrar",0);apply.addActionListener(e->reload());
        filters.add(HotelTheme.createLabel("Buscar"));filters.add(search);filters.add(HotelTheme.createLabel("Estado"));filters.add(status);filters.add(apply);
        table.setAutoCreateRowSorter(true);HotelTheme.styleTable(table);table.setRowHeight(34);table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths={56,135,145,180,150,82,80,65,108,145,145,105,115,105};
        for(int i=0;i<widths.length;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane scroll=new JScrollPane(table);scroll.setBorder(BorderFactory.createLineBorder(HotelTheme.BORDER));
        JPanel tools=new JPanel();tools.setOpaque(false);tools.setLayout(new javax.swing.BoxLayout(tools,javax.swing.BoxLayout.Y_AXIS));
        JPanel workActions=actionRow("EJECUCIÓN");
        JButton assign=compactButton("Asignar especialista",0);assign.setVisible(admin);assign.addActionListener(e->assign());workActions.add(withSelection(assign));
        JButton start=compactButton("Iniciar",1);start.setVisible(canEdit);start.addActionListener(e->runAction(()->DAO.iniciar(selectedId(),user.id(),admin),"Trabajo iniciado."));workActions.add(withSelection(start));
        JButton wait=compactButton("Poner en espera",0);wait.setVisible(canEdit);wait.addActionListener(e->waitOrder());workActions.add(withSelection(wait));
        JButton close=compactButton("Cerrar trabajo",1);close.setVisible(canEdit);close.addActionListener(e->closeOrder());workActions.add(withSelection(close));
        JButton cancel=compactButton("Cancelar",2);cancel.setVisible(canEdit);cancel.addActionListener(e->cancelOrder());workActions.add(withSelection(cancel));
        JPanel recordActions=actionRow("REGISTRO Y CONSULTA");
        JButton note=compactButton("Añadir seguimiento",0);note.setVisible(canEdit);note.addActionListener(e->addNote());recordActions.add(withSelection(note));
        JButton measurement=compactButton("Registrar medición",0);measurement.setVisible(canEdit);measurement.addActionListener(e->addMeasurement());recordActions.add(withSelection(measurement));
        JButton history=compactButton("Historial",0);history.addActionListener(e->showHistory());recordActions.add(withSelection(history));
        JButton details=compactButton("Ver detalles",0);details.addActionListener(e->showDetails());recordActions.add(withSelection(details));
        tools.add(workActions);tools.add(recordActions);refreshSelectionActions();
        table.getSelectionModel().addListSelectionListener(this::selectionChanged);
        JPanel content=new JPanel(new BorderLayout(8,8));content.setOpaque(false);content.add(filters,BorderLayout.NORTH);content.add(scroll,BorderLayout.CENTER);content.add(tools,BorderLayout.SOUTH);
        JPanel card=HotelTheme.createCard("Órdenes de trabajo","Las tareas se asignan a profesionales de la especialidad correspondiente.",null);card.add(content,BorderLayout.CENTER);root.add(card,BorderLayout.CENTER);
        message.setFont(HotelTheme.BODY_SM);message.setForeground(HotelTheme.MUTED);root.add(message,BorderLayout.SOUTH);
    }

    private void reload(){
        try{model.setRowCount(0);String selected=(String)status.getSelectedItem();List<MantenimientoDao.Orden> rows=DAO.listarOrdenes(user.id(),viewAll,search.getText(),"Todos".equals(selected)?"":selected);
            for(MantenimientoDao.Orden o:rows)model.addRow(new Object[]{o.id(),o.tipoTrabajo(),o.activo(),o.zona()+" · "+o.ubicacion(),o.responsable(),o.prioridad(),o.riesgo(),o.critica()?"Sí":"No",o.fechaProgramada()==null?"—":o.fechaProgramada(),o.fechaInicio()==null?"—":o.fechaInicio().toString().replace('T',' '),o.fechaCierre()==null?"—":o.fechaCierre().toString().replace('T',' '),o.fechaSiguiente()==null?"—":o.fechaSiguiente(),o.estado(),o.costoReal()==null?"—":"B/. "+o.costoReal()});
            message.setText(rows.size()+" solicitud(es) encontrada(s)."+(!admin?" Se muestran las asignadas a tu cuenta y las registradas por ti.":""));
        }catch(Exception ex){showError("No se pudo consultar mantenimiento. Ejecuta primero el script SQL de mantenimiento.",ex);}
    }

    private void newOrder(){
        try{
            List<MantenimientoDao.Activo> assets=DAO.activos();if(assets.isEmpty())throw new IllegalArgumentException("Registra al menos un activo antes de crear solicitudes.");
            JComboBox<MantenimientoDao.Activo> asset=new JComboBox<>(assets.toArray(MantenimientoDao.Activo[]::new));
            JComboBox<String> type=new JComboBox<>(TIPOS),skill=new JComboBox<>(ESPECIALIDADES),plan=new JComboBox<>(new String[]{"CORRECTIVO","PREVENTIVO"}),priority=new JComboBox<>(PRIORIDADES),risk=new JComboBox<>(RIESGOS),frequency=new JComboBox<>(FRECUENCIAS);
            compactCombo(asset);compactCombo(type);compactCombo(skill);compactCombo(plan);compactCombo(priority);compactCombo(risk);compactCombo(frequency);
            JCheckBox critical=new JCheckBox("Marcar como crítica");DatePickerField date=new DatePickerField(true);date.setDate(null);JTextField cost=HotelTheme.createTextField();cost.setText("0.00");cost.setColumns(12);
            JTextArea description=new JTextArea(3,24),method=new JTextArea(3,24);description.setLineWrap(true);method.setLineWrap(true);
            JComboBox<ProfessionalChoice> pro=new JComboBox<>();pro.setEnabled(admin);Runnable loadPros=()->{try{pro.removeAllItems();pro.addItem(new ProfessionalChoice(null));for(MantenimientoDao.Profesional p:DAO.profesionales((String)skill.getSelectedItem()))pro.addItem(new ProfessionalChoice(p));}catch(SQLException ex){showError("No se pudo cargar el personal.",ex);}};
            skill.addActionListener(e->loadPros.run());loadPros.run();compactCombo(pro);
            priority.setSelectedItem("MEDIA");
            date.putClientProperty("hotelsys.fieldLabel","Fecha programada");
            plan.addActionListener(e->{boolean preventive="PREVENTIVO".equals(plan.getSelectedItem());frequency.setEnabled(preventive);date.setDateEnabled(preventive);date.putClientProperty("hotelsys.requiredOverride",preventive);if(preventive&&"NO_APLICA".equals(frequency.getSelectedItem()))frequency.setSelectedItem("MENSUAL");if(!preventive){frequency.setSelectedItem("NO_APLICA");date.setDate(null);}});frequency.setEnabled(false);date.setDateEnabled(false);date.putClientProperty("hotelsys.requiredOverride",false);
            int result=dialog("Registrar solicitud de mantenimiento",new Object[][]{
                {new DialogSection("DETALLES DE LA SOLICITUD")},
                {"Activo y ubicación",asset},{"Tipo de trabajo",type},{"Especialidad requerida",skill},{"Profesional asignado",pro},
                {"Prioridad",priority},{"Nivel de riesgo",risk},{"",critical},
                {new DialogSection("PLANIFICACIÓN Y COSTO")},
                {"Tipo de plan",plan},{"Fecha programada",date},{"Frecuencia",frequency},{"Costo estimado (B/.)",cost},
                {new DialogSection("DESCRIPCIÓN DEL TRABAJO")},
                {"Solicitud",new JScrollPane(description)},{"Método de trabajo",new JScrollPane(method)}
            });if(result!=JOptionPane.OK_OPTION)return;
            LocalDate planned=date.getDate();BigDecimal amount=parseMoney(cost,"Costo estimado");
            ProfessionalChoice choice=(ProfessionalChoice)pro.getSelectedItem();Integer proId=choice==null||choice.value==null?null:choice.value.id();
            int id=DAO.crearOrden(((MantenimientoDao.Activo)asset.getSelectedItem()).id(),(String)type.getSelectedItem(),(String)plan.getSelectedItem(),(String)skill.getSelectedItem(),(String)priority.getSelectedItem(),(String)risk.getSelectedItem(),critical.isSelected(),description.getText(),method.getText(),planned,(String)frequency.getSelectedItem(),amount,proId,user.id());
            JOptionPane.showMessageDialog(root,"Solicitud #"+id+" registrada.","Mantenimiento",JOptionPane.INFORMATION_MESSAGE);reload();
        }catch(Exception ex){showError("No se pudo registrar la solicitud.",ex);}
    }

    private void newAsset(){
        JTextField name=HotelTheme.createTextField(),location=HotelTheme.createTextField();name.setColumns(20);location.setColumns(20);JTextArea desc=new JTextArea(3,20);JComboBox<String> category=new JComboBox<>(new String[]{"AREA","EQUIPO"}),zone=new JComboBox<>(new String[]{"INTERIOR","EXTERIOR"});compactCombo(category);compactCombo(zone);
        if(dialog("Registrar área o equipo",new Object[][]{{"Nombre",name},{"Categoría",category},{"Zona",zone},{"Ubicación precisa",location},{"Descripción",new JScrollPane(desc)}})!=JOptionPane.OK_OPTION)return;
        try{DAO.guardarActivo(name.getText(),(String)category.getSelectedItem(),(String)zone.getSelectedItem(),location.getText(),desc.getText());reload();}catch(Exception ex){showError("No se pudo registrar el activo.",ex);}
    }

    private void newProfessional(){
        try{
            JTextField name=HotelTheme.createTextField(),phone=HotelTheme.createTextField(),email=HotelTheme.createTextField();name.setColumns(20);phone.setColumns(15);email.setColumns(20);JComboBox<String> specialty=new JComboBox<>(ESPECIALIDADES);compactCombo(specialty);
            JComboBox<AccountChoice> account=new JComboBox<>();account.addItem(new AccountChoice(null));for(MantenimientoDao.CuentaPersonal a:DAO.cuentasPersonalDisponibles())account.addItem(new AccountChoice(a));compactCombo(account);
            if(dialog("Registrar profesional",new Object[][]{{"Nombre completo",name},{"Especialidad",specialty},{"Teléfono",phone},{"Correo",email},{"Cuenta de acceso (opcional)",account}})!=JOptionPane.OK_OPTION)return;
            AccountChoice choice=(AccountChoice)account.getSelectedItem();Integer userId=choice==null||choice.value==null?null:choice.value.id();
            DAO.guardarProfesional(name.getText(),(String)specialty.getSelectedItem(),phone.getText(),email.getText(),userId);reload();
        }catch(Exception ex){showError("No se pudo registrar el profesional.",ex);}
    }

    private void assign(){try{int id=selectedId();MantenimientoDao.Orden selected=selectedOrder();List<MantenimientoDao.Profesional> staff=DAO.profesionales(selected.especialidad());if(staff.isEmpty())throw new IllegalArgumentException("No hay profesionales activos de especialidad "+selected.especialidad()+".");JComboBox<MantenimientoDao.Profesional> box=new JComboBox<>(staff.toArray(MantenimientoDao.Profesional[]::new));compactCombo(box);if(JOptionPane.showConfirmDialog(root,box,"Asignar especialista",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;DAO.asignar(id,((MantenimientoDao.Profesional)box.getSelectedItem()).id(),user.id(),admin);reload();}catch(Exception ex){showError("No se pudo asignar la solicitud.",ex);}}
    private void addNote(){try{String text=JOptionPane.showInputDialog(root,"Nota de avance:","Seguimiento",JOptionPane.PLAIN_MESSAGE);if(text==null)return;DAO.agregarSeguimiento(selectedId(),user.id(),admin,text);reload();}catch(Exception ex){showError("No se pudo registrar el seguimiento.",ex);}}
    private void waitOrder(){try{String text=JOptionPane.showInputDialog(root,"Motivo de la espera (por ejemplo, falta de material):","Poner en espera",JOptionPane.PLAIN_MESSAGE);if(text==null)return;DAO.ponerEnEspera(selectedId(),user.id(),admin,text);reload();}catch(Exception ex){showError("No se pudo actualizar el estado.",ex);}}
    private void closeOrder(){try{JTextArea done=new JTextArea(3,24),materials=new JTextArea(3,24);JTextField cost=new JTextField("0.00",12);if(dialog("Cerrar trabajo",new Object[][]{{"Trabajo realizado",new JScrollPane(done)},{"Materiales utilizados",new JScrollPane(materials)},{"Costo real (B/.)",cost}})!=JOptionPane.OK_OPTION)return;DAO.cerrar(selectedId(),user.id(),admin,done.getText(),materials.getText(),new BigDecimal(cost.getText().trim()));reload();}catch(Exception ex){showError("No se pudo cerrar el trabajo.",ex);}}
    private void cancelOrder(){try{String reason=JOptionPane.showInputDialog(root,"Motivo de cancelación:","Cancelar solicitud",JOptionPane.WARNING_MESSAGE);if(reason==null)return;DAO.cancelar(selectedId(),user.id(),admin,reason);reload();}catch(Exception ex){showError("No se pudo cancelar la solicitud.",ex);}}
    private void addMeasurement(){try{JComboBox<String> parameter=new JComboBox<>(new String[]{"pH","Cloro libre","Temperatura","Presión","Caudal","Voltaje","Otro"});compactCombo(parameter);JTextField value=new JTextField("",12),unit=new JTextField("",10);JTextArea note=new JTextArea(2,20);if(dialog("Registrar medición de mantenimiento",new Object[][]{{"Parámetro",parameter},{"Valor",value},{"Unidad",unit},{"Observación",new JScrollPane(note)}})!=JOptionPane.OK_OPTION)return;DAO.registrarMedicion(selectedId(),user.id(),admin,(String)parameter.getSelectedItem(),new BigDecimal(value.getText().trim()),unit.getText(),note.getText());reload();}catch(Exception ex){showError("No se pudo registrar la medición.",ex);}}
    private void showHistory(){try{MantenimientoDao.Orden order=selectedOrder();List<MantenimientoDao.Seguimiento> events=DAO.seguimiento(order.id(),user.id(),viewAll);List<MantenimientoDao.Medicion> measures=DAO.mediciones(order.id(),user.id(),viewAll);StringBuilder text=new StringBuilder("Historial de solicitud #").append(order.id()).append("\n\nSEGUIMIENTO\n");for(MantenimientoDao.Seguimiento e:events)text.append(e.fecha()).append(" · ").append(e.usuario()).append(" · ").append(e.estado()).append("\n").append(e.nota()).append("\n\n");if(!measures.isEmpty()){text.append("MEDICIONES\n");for(MantenimientoDao.Medicion m:measures)text.append(m.fecha()).append(" · ").append(m.usuario()).append(" · ").append(m.parametro()).append(": ").append(m.valor()).append(" ").append(m.unidad()).append(" — ").append(m.observacion()==null?"":m.observacion()).append("\n");}JTextArea area=new JTextArea(text.toString(),18,62);area.setEditable(false);JOptionPane.showMessageDialog(root,new JScrollPane(area),"Seguimiento e historial",JOptionPane.INFORMATION_MESSAGE);}catch(Exception ex){showError("No se pudo cargar el historial.",ex);}}

    private void showDetails(){try{MantenimientoDao.Orden o=selectedOrder();String text="Orden #"+o.id()+" — "+o.estado()+"\n\nActivo: "+o.activo()+" ("+o.categoriaActivo()+")\nZona y ubicación: "+o.zona()+" · "+o.ubicacion()+"\nTipo / plan: "+o.tipoTrabajo()+" · "+o.plan()+"\nEspecialidad: "+o.especialidad()+"\nResponsable: "+o.responsable()+"\nPrioridad: "+o.prioridad()+" · Riesgo: "+o.riesgo()+" · Crítica: "+(o.critica()?"Sí":"No")+"\nProgramada: "+o.fechaProgramada()+" · Frecuencia: "+o.frecuencia()+" · Próxima: "+o.fechaSiguiente()+"\nInicio: "+o.fechaInicio()+" · Fin: "+o.fechaCierre()+"\nCosto estimado: B/. "+o.costoEstimado()+" · Costo real: "+o.costoReal()+"\n\nSolicitud:\n"+o.descripcion()+"\n\nPlan de trabajo:\n"+o.metodo()+"\n\nMateriales:\n"+o.materiales()+"\n\nTrabajo realizado:\n"+o.trabajoRealizado();JTextArea area=new JTextArea(text,22,70);area.setEditable(false);JOptionPane.showMessageDialog(root,new JScrollPane(area),"Detalle de mantenimiento",JOptionPane.INFORMATION_MESSAGE);}catch(Exception ex){showError("No se pudo cargar el detalle.",ex);}}
    private MantenimientoDao.Orden selectedOrder() throws SQLException {int id=selectedId();return DAO.listarOrdenes(user.id(),viewAll,"","").stream().filter(o->o.id()==id).findFirst().orElseThrow(()->new SecurityException("La solicitud no existe o no está asignada a tu cuenta."));}
    private int selectedId(){int row=table.getSelectedRow();if(row<0)throw new IllegalArgumentException("Selecciona una solicitud de la tabla.");return ((Number)table.getValueAt(table.convertRowIndexToModel(row),0)).intValue();}
    private void runAction(SqlAction action,String success){try{action.run();reload();message.setText(success);}catch(Exception ex){showError("No se pudo actualizar la solicitud.",ex);}}
    private JPanel actionRow(String title){JPanel row=new JPanel(new FlowLayout(FlowLayout.LEFT,6,3));row.setOpaque(false);JLabel label=new JLabel(title);label.setFont(HotelTheme.LABEL_SM);label.setForeground(HotelTheme.MUTED);label.setPreferredSize(new Dimension(142,28));row.add(label);return row;}
    private JButton withSelection(JButton button){selectionButtons.add(button);return button;}
    private void selectionChanged(ListSelectionEvent event){if(!event.getValueIsAdjusting())refreshSelectionActions();}
    private void refreshSelectionActions(){boolean selected=table.getSelectedRow()>=0;for(JButton button:selectionButtons)button.setEnabled(selected&&button.isVisible());}
    private static JButton compactButton(String text,int kind){
        JButton button=switch(kind){case 1->HotelTheme.createPrimaryButton(text);case 2->HotelTheme.createDangerButton(text);default->HotelTheme.createSecondaryButton(text);};
        button.setFont(HotelTheme.BODY_SM.deriveFont(Font.BOLD,11f));
        int width=Math.min(164,Math.max(92,button.getFontMetrics(button.getFont()).stringWidth(text)+28));
        Dimension size=new Dimension(width,30);button.setPreferredSize(size);button.setMinimumSize(new Dimension(84,30));button.setMaximumSize(new Dimension(164,30));
        button.setMargin(new Insets(3,8,3,8));return button;
    }
    private static <T> JComboBox<T> compactCombo(JComboBox<T> combo){combo.setMaximumRowCount(6);return combo;}
    private int dialog(String title,Object[][] fields){
        Window owner=SwingUtilities.getWindowAncestor(root);
        JDialog dialog=new JDialog(owner,title,Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel shell=new JPanel(new BorderLayout(0,0));shell.setBackground(HotelTheme.BACKGROUND);
        JPanel header=new JPanel(new BorderLayout(0,4));header.setBackground(HotelTheme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,HotelTheme.BORDER),BorderFactory.createEmptyBorder(16,22,14,22)));
        JLabel heading=new JLabel(title);heading.setFont(HotelTheme.HEADLINE);heading.setForeground(HotelTheme.TEXT);header.add(heading,BorderLayout.NORTH);
        JLabel hint=new JLabel("Completa la información y guarda para registrar los cambios.");hint.setFont(HotelTheme.BODY_SM);hint.setForeground(HotelTheme.MUTED);header.add(hint,BorderLayout.SOUTH);
        shell.add(header,BorderLayout.NORTH);

        JPanel form=new JPanel(new GridBagLayout());form.setBackground(HotelTheme.SURFACE);form.setBorder(BorderFactory.createEmptyBorder(10,18,12,18));
        GridBagConstraints gbc=new GridBagConstraints();gbc.insets=new Insets(4,6,4,6);gbc.gridy=0;gbc.fill=GridBagConstraints.HORIZONTAL;
        for(Object[] field:fields){
            if(field[0] instanceof DialogSection section){
                JPanel separator=new JPanel(new BorderLayout(0,5));separator.setOpaque(false);
                JLabel sectionLabel=new JLabel(section.title());sectionLabel.setFont(HotelTheme.LABEL_SM.deriveFont(Font.BOLD,11f));sectionLabel.setForeground(HotelTheme.PRIMARY);separator.add(sectionLabel,BorderLayout.NORTH);separator.add(new javax.swing.JSeparator(),BorderLayout.SOUTH);
                gbc.gridx=0;gbc.gridwidth=2;gbc.weightx=1;gbc.insets=new Insets(10,6,3,6);form.add(separator,gbc);gbc.gridy++;gbc.gridwidth=1;gbc.insets=new Insets(4,6,4,6);continue;
            }
            JLabel label=new JLabel((String)field[0]);label.setFont(HotelTheme.LABEL_SM);label.setForeground(HotelTheme.TEXT);
            label.setPreferredSize(new Dimension(190,34));gbc.gridx=0;gbc.weightx=0;gbc.anchor=GridBagConstraints.CENTER;form.add(label,gbc);
            Component control=(Component)field[1];int height=36;
            if(control instanceof JScrollPane){height=76;control.setMinimumSize(new Dimension(280,height));}
            else if(control instanceof JCheckBox)height=30;
            control.setPreferredSize(new Dimension(420,height));
            if(control instanceof JComboBox<?> combo)combo.setMaximumRowCount(6);
            gbc.gridx=1;gbc.weightx=1;gbc.anchor=GridBagConstraints.CENTER;form.add(control,gbc);gbc.gridy++;
            JLabel feedback=new JLabel(" ");feedback.setFont(HotelTheme.LABEL_SM);feedback.setForeground(HotelTheme.DANGER);feedback.setVisible(true);
            JComponent target=validationTarget(control);
            if(target!=null){target.putClientProperty("hotelsys.fieldLabel",field[0]);target.putClientProperty("hotelsys.fieldFeedback",feedback);int max=fieldMaximum((String)field[0]);if(max>0)target.putClientProperty("hotelsys.maxLength",max);}
            gbc.gridx=0;gbc.gridwidth=2;gbc.weightx=1;gbc.insets=new Insets(0,6,2,6);gbc.anchor=GridBagConstraints.WEST;form.add(feedback,gbc);gbc.gridy++;gbc.gridwidth=1;gbc.insets=new Insets(4,6,4,6);
        }
        JScrollPane scroller=new JScrollPane(form,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroller.setBorder(BorderFactory.createEmptyBorder());scroller.getViewport().setBackground(HotelTheme.SURFACE);
        int viewportHeight=Math.min(480,Math.max(180,form.getPreferredSize().height));scroller.setPreferredSize(new Dimension(680,viewportHeight));shell.add(scroller,BorderLayout.CENTER);

        FormValidation validation=FormValidation.attach(form);
        JButton cancel=compactButton("Cancelar",0),save=compactButton("Guardar",1);final int[] result={JOptionPane.CANCEL_OPTION};
        cancel.addActionListener(e->{result[0]=JOptionPane.CANCEL_OPTION;dialog.dispose();});
        save.addActionListener(e->{if(!validation.validateVisible())return;result[0]=JOptionPane.OK_OPTION;dialog.dispose();});
        JPanel footer=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));footer.setBackground(HotelTheme.SURFACE_LOW);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,HotelTheme.BORDER),BorderFactory.createEmptyBorder(12,18,12,18)));
        footer.add(cancel);footer.add(save);shell.add(footer,BorderLayout.SOUTH);
        dialog.setContentPane(shell);dialog.getRootPane().setDefaultButton(save);dialog.setMinimumSize(new Dimension(680,420));
        int dialogHeight=Math.min(760,viewportHeight+header.getPreferredSize().height+footer.getPreferredSize().height+32);
        dialog.setSize(760,Math.max(420,dialogHeight));dialog.setResizable(true);dialog.setLocationRelativeTo(root);dialog.setVisible(true);
        return result[0];
    }
    private void showError(String context,Exception ex){String detail=ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage();message.setText(context+" "+detail);message.setForeground(HotelTheme.DANGER_TEXT);JOptionPane.showMessageDialog(root,context+"\n"+detail,"Mantenimiento",JOptionPane.ERROR_MESSAGE);}
    private static JComponent validationTarget(Component control){if(control instanceof JScrollPane scroll&&scroll.getViewport().getView() instanceof JComponent child)return child;return control instanceof JComponent component?component:null;}
    private static int fieldMaximum(String label){String value=label.toLowerCase(java.util.Locale.ROOT);if(value.contains("nombre completo"))return 150;if(value.equals("nombre"))return 120;if(value.contains("ubicación precisa"))return 180;if(value.contains("especialidad"))return 60;if(value.contains("teléfono"))return 40;if(value.contains("correo"))return 150;if(value.contains("tipo de trabajo"))return 70;if(value.equals("parámetro"))return 70;if(value.equals("unidad"))return 30;if(value.contains("observación"))return 500;return 0;}
    private static BigDecimal parseMoney(JTextField field,String label){try{return new BigDecimal(field.getText().trim());}catch(RuntimeException ex){throw new IllegalArgumentException(label+": ingresa un importe válido con hasta dos decimales.");}}
    private record ProfessionalChoice(MantenimientoDao.Profesional value){@Override public String toString(){return value==null?"Sin asignar":value.toString();}}
    private record AccountChoice(MantenimientoDao.CuentaPersonal value){@Override public String toString(){return value==null?"Sin vincular":value.toString();}}
    private record DialogSection(String title){}
    @FunctionalInterface private interface SqlAction{void run() throws Exception;}
}
