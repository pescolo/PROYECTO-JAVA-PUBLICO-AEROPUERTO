//_______________________________________________________________________________ 
//______________________AeropuertoFramame.java_______________________________________________
//_______________________________________________________________________________

package proyAeropuerto;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;

/**
 * Ventana principal de la aplicación de simulación de aeropuerto.
 */
public class AeropuertoFrame extends JFrame {

    private JTextField txtTiempoMaximo;
    private JButton btnIniciar;

    private PanelSimulacion panelSimulacion;

    private SimuladorAeropuerto simulador;
    private Timer timer;

    /**
     * Crea la ventana de la simulación y todos sus componentes.
     */
    public AeropuertoFrame() {
        super("Simulación de Aeropuerto");

        setLayout(new BorderLayout());

        // Panel superior de configuración
        JPanel panelConfig = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelConfig.setBorder(BorderFactory.createTitledBorder("Configuración"));

        panelConfig.add(new JLabel("Tiempo máximo (minutos):"));
        txtTiempoMaximo = new JTextField("600", 8);
        panelConfig.add(txtTiempoMaximo);

        btnIniciar = new JButton("Iniciar simulación");
        panelConfig.add(btnIniciar);

        add(panelConfig, BorderLayout.NORTH);

        // Panel central de simulación
        panelSimulacion = new PanelSimulacion();
        panelSimulacion.setBorder(BorderFactory.createTitledBorder("Operación del aeropuerto"));
        add(panelSimulacion, BorderLayout.CENTER);

        // Acción del botón
        btnIniciar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                iniciarSimulacion();
            }
        });

        // Timer para animación (cada 200 ms avanza DELTA_T minutos)
        timer = new Timer(200, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (simulador == null) {
                    return;
                }
                if (!simulador.isFinalizada()) {
                    simulador.paso();
                    panelSimulacion.repaint();
                } else {
                    timer.stop();
                    btnIniciar.setEnabled(true);
                    JOptionPane.showMessageDialog(AeropuertoFrame.this,
                            "Simulación finalizada.", "Fin",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            }
        });

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 500);
        setLocationRelativeTo(null);
    }

    /**
     * Inicializa o reinicia la simulación con el tiempo máximo indicado.
     */
    private void iniciarSimulacion() {
        int tiempo;
        try {
            tiempo = Integer.parseInt(txtTiempoMaximo.getText());
            if (tiempo <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Ingrese un tiempo máximo válido (entero positivo).",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Detener timer anterior si existe y está corriendo
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }

        simulador = new SimuladorAeropuerto(tiempo);
        panelSimulacion.setSimulador(simulador);
        btnIniciar.setEnabled(false);
        timer.start();
    }
}

//_______________________________________________________________________________
//___________________________Avion_______________________________________________
//_______________________________________________________________________________

package proyAeropuerto;

/**
 * Clase que modela un avión que desea aterrizar o despegar.
 * Implementa Comparable para poder ser usado en una cola de prioridad
 * de emergencias.
 */
public class Avion implements Comparable<Avion> {

    private String id;
    private TipoOperacion tipoOperacion;
    private NivelEmergencia nivelEmergencia; // sólo para emergencias

    // tiempos referidos al tiempo de simulación (en minutos)
    private int tiempoLlegadaSistema;
    private int tiempoEntradaPista = -1; // -1 indica que aún no ha entrado a pista
    private int tiempoSalidaPista = -1; // -1 indica que aún no ha salido de pista

    private int idPistaAsignada = -1;

    /**
     * Crea un nuevo avión.
     *
     * @param id                  identificador del avión
     * @param tipoOperacion       tipo de operación (aterrizaje normal, emergencia o despegue)
     * @param nivelEmergencia     nivel de emergencia (sólo si es aterrizaje de emergencia)
     * @param tiempoLlegadaSistema instante en que ingresa al sistema (minutos)
     */
    public Avion(String id, TipoOperacion tipoOperacion,
                 NivelEmergencia nivelEmergencia, int tiempoLlegadaSistema) {
        this.id = id;
        this.tipoOperacion = tipoOperacion;
        this.nivelEmergencia = nivelEmergencia;
        this.tiempoLlegadaSistema = tiempoLlegadaSistema;
    }

    public String getId() {
        return id;
    }

    public TipoOperacion getTipoOperacion() {
        return tipoOperacion;
    }

    public NivelEmergencia getNivelEmergencia() {
        return nivelEmergencia;
    }

    public int getTiempoLlegadaSistema() {
        return tiempoLlegadaSistema;
    }

    public int getTiempoEntradaPista() {
        return tiempoEntradaPista;
    }

    public void setTiempoEntradaPista(int tiempoEntradaPista) {
        this.tiempoEntradaPista = tiempoEntradaPista;
    }

    public int getTiempoSalidaPista() {
        return tiempoSalidaPista;
    }

    public void setTiempoSalidaPista(int tiempoSalidaPista) {
        this.tiempoSalidaPista = tiempoSalidaPista;
    }

    public int getIdPistaAsignada() {
        return idPistaAsignada;
    }

    public void setIdPistaAsignada(int idPistaAsignada) {
        this.idPistaAsignada = idPistaAsignada;
    }

    /**
     * Compara este avión con otro para determinar el orden de prioridad.
     * Un avión con emergencia más grave tiene mayor prioridad.
     * Si tienen el mismo nivel de emergencia, se prioriza el que llegó antes.
     * 
     * @param otro otro avión a comparar, no debe ser null
     * @return valor negativo si this tiene menor prioridad, positivo si tiene mayor,
     *         cero si tienen la misma prioridad
     * @throws NullPointerException si otro es null
     */
    @Override
    public int compareTo(Avion otro) {
        if (otro == null) {
            throw new NullPointerException("No se puede comparar con un avión null");
        }
        // Si alguno no tiene nivel de emergencia, no deberían estar en la cola de emergencias
        // pero por seguridad, si ambos son null, son iguales
        if (this.nivelEmergencia == null && otro.nivelEmergencia == null) {
            return 0;
        }
        if (this.nivelEmergencia == null) {
            return -1; // El que no tiene emergencia tiene menor prioridad
        }
        if (otro.nivelEmergencia == null) {
            return 1; // El que tiene emergencia tiene mayor prioridad
        }
        // CATASTROFICA debe salir primero que GRAVE, y ésta antes que LEVE
        int thisPri = prioridadNumerica(this.nivelEmergencia);
        int otherPri = prioridadNumerica(otro.nivelEmergencia);

        if (thisPri != otherPri) {
            return Integer.compare(thisPri, otherPri);
        }
        // si tienen misma prioridad, el que llegó antes va primero
        return Integer.compare(otro.tiempoLlegadaSistema, this.tiempoLlegadaSistema);
    }

    /**
     * Convierte el nivel de emergencia en un número de prioridad.
     * Mayor valor => mayor prioridad.
     * 
     * @param nivel nivel de emergencia, no debe ser null
     * @return número de prioridad (3 para CATASTROFICA, 2 para GRAVE, 1 para LEVE, 0 para otros)
     */
    private int prioridadNumerica(NivelEmergencia nivel) {
        if (nivel == null) {
            return 0;
        }
        switch (nivel) {
            case CATASTROFICA:
                return 3;
            case GRAVE:
                return 2;
            case LEVE:
                return 1;
            default:
                return 0;
        }
    }
}


//_______________________________________________________________________________
//___________________________ColaEmergencias_____________________________________
//_______________________________________________________________________________
package proyAeropuerto;

/**
 * Cola específica para manejar aviones en emergencia
 * utilizando una cola de prioridad.
 */
public class ColaEmergencias {

    private final MyPriorityQueue<Avion> cola = new MyPriorityQueue<>();

    /**
     * Encola un avión en emergencia.
     *
     * @param a avión a agregar, no debe ser null
     * @throws NullPointerException si el avión es null
     */
    public void encolar(Avion a) {
        if (a == null) {
            throw new NullPointerException("No se puede encolar un avión null");
        }
        cola.enqueue(a);
    }

    /**
     * Desencola el avión con mayor prioridad de emergencia.
     *
     * @return avión a atender o null si la cola está vacía
     */
    public Avion desencolar() {
        return cola.dequeue();
    }

    /**
     * Indica si la cola está vacía.
     *
     * @return true si no contiene aviones
     */
    public boolean estaVacia() {
        return cola.isEmpty();
    }

    /**
     * Retorna la cantidad de aviones en emergencia en la cola.
     *
     * @return tamaño de la cola
     */
    public int tamano() {
        return cola.getSize();
    }
}



//_______________________________________________________________________________
//___________________________Estadisticas________________________________________
//_______________________________________________________________________________
package proyAeropuerto;

/**
 * Clase que acumula y calcula las métricas de la simulación.
 */
public class Estadisticas {

    // Esperas y servicios para emergencias (todas las pistas)
    private long sumaEsperaEmergencias;
    private long sumaServicioEmergencias;
    private int cantEmergencias;

    // Esperas/servicios para todos los aterrizajes (emergencia + normal)
    private long sumaEsperaAterrizajesTotal;
    private long sumaServicioAterrizajesTotal;
    private int cantAterrizajesTotal;

    // Espera para aterrizajes normales por pista
    private final long[] sumaEsperaAterrizajesNormalesPorPista = new long[SimuladorAeropuerto.NUM_PISTAS];
    private final int[] cantAterrizajesNormalesPorPista = new int[SimuladorAeropuerto.NUM_PISTAS];

    // Espera y servicio para despegues por pista
    private final long[] sumaEsperaDespeguesPorPista = new long[SimuladorAeropuerto.NUM_PISTAS];
    private final long[] sumaServicioDespeguesPorPista = new long[SimuladorAeropuerto.NUM_PISTAS];
    private final int[] cantDespeguesPorPista = new int[SimuladorAeropuerto.NUM_PISTAS];

    /**
     * Registra la finalización de la atención de un avión.
     *
     * @param avion    avión atendido, no debe ser null
     * @param espera   tiempo de espera en minutos
     * @param servicio tiempo de servicio en minutos
     * @param idPista  pista donde fue atendido
     * @throws NullPointerException si el avión es null
     */
    public void registrarFinalizacion(Avion avion, int espera, int servicio, int idPista) {
        if (avion == null) {
            throw new NullPointerException("El avión no puede ser null");
        }
        switch (avion.getTipoOperacion()) {
            case ATERRIZAJE_EMERGENCIA:
                sumaEsperaEmergencias += espera;
                sumaServicioEmergencias += servicio;
                cantEmergencias++;

                sumaEsperaAterrizajesTotal += espera;
                sumaServicioAterrizajesTotal += servicio;
                cantAterrizajesTotal++;
                break;
            case ATERRIZAJE_NORMAL:
                sumaEsperaAterrizajesTotal += espera;
                sumaServicioAterrizajesTotal += servicio;
                cantAterrizajesTotal++;

                if (idPista >= 0 && idPista < SimuladorAeropuerto.NUM_PISTAS) {
                    sumaEsperaAterrizajesNormalesPorPista[idPista] += espera;
                    cantAterrizajesNormalesPorPista[idPista]++;
                }
                break;
            case DESPEGUE:
                if (idPista >= 0 && idPista < SimuladorAeropuerto.NUM_PISTAS) {
                    sumaEsperaDespeguesPorPista[idPista] += espera;
                    sumaServicioDespeguesPorPista[idPista] += servicio;
                    cantDespeguesPorPista[idPista]++;
                }
                break;
            default:
                break;
        }
    }

    /**
     * Retorna el promedio de tiempo de espera para aviones en emergencia.
     *
     * @return promedio de tiempo de espera en minutos, o 0.0 si no hay emergencias registradas
     */
    public double getPromedioEsperaEmergencias() {
        return cantEmergencias == 0 ? 0.0
                : (double) sumaEsperaEmergencias / cantEmergencias;
    }

    /**
     * @param pista índice de pista (0,1,2)
     * @return promedio de espera de aterrizajes normales en la pista dada.
     */
    public double getPromedioEsperaAterrizajesNormalesPista(int pista) {
        if (pista < 0 || pista >= SimuladorAeropuerto.NUM_PISTAS || cantAterrizajesNormalesPorPista[pista] == 0) {
            return 0.0;
        }
        return (double) sumaEsperaAterrizajesNormalesPorPista[pista]
                / cantAterrizajesNormalesPorPista[pista];
    }

    /**
     * Retorna el tiempo promedio de espera de aterrizaje para todos los aviones en aterrizaje.
     *
     * @return tiempo promedio de espera en minutos, o 0.0 si no hay aterrizajes registrados
     */
    public double getPromedioEsperaAterrizajesTotal() {
        return cantAterrizajesTotal == 0 ? 0.0
                : (double) sumaEsperaAterrizajesTotal / cantAterrizajesTotal;
    }

    /**
     * @param pista índice de pista (0,1,2)
     * @return tiempo promedio de espera de despegue por pista.
     */
    public double getPromedioEsperaDespeguePista(int pista) {
        if (pista < 0 || pista >= SimuladorAeropuerto.NUM_PISTAS || cantDespeguesPorPista[pista] == 0) {
            return 0.0;
        }
        return (double) sumaEsperaDespeguesPorPista[pista]
                / cantDespeguesPorPista[pista];
    }

    /**
     * Retorna el tiempo promedio de servicio de aterrizaje para todos los aviones en aterrizaje.
     *
     * @return tiempo promedio de servicio en minutos, o 0.0 si no hay aterrizajes registrados
     */
    public double getPromedioServicioAterrizajesTotal() {
        return cantAterrizajesTotal == 0 ? 0.0
                : (double) sumaServicioAterrizajesTotal / cantAterrizajesTotal;
    }

    /**
     * @param pista índice de pista (0,1,2)
     * @return tiempo promedio de despegue por pista (duración del servicio).
     */
    public double getPromedioServicioDespeguePista(int pista) {
        if (pista < 0 || pista >= SimuladorAeropuerto.NUM_PISTAS || cantDespeguesPorPista[pista] == 0) {
            return 0.0;
        }
        return (double) sumaServicioDespeguesPorPista[pista]
                / cantDespeguesPorPista[pista];
    }

    /**
     * Retorna la cantidad de emergencias registradas.
     *
     * @return número de emergencias atendidas
     */
    public long getCantEmergencias() {
        return cantEmergencias;
    }

    /**
     * Retorna la cantidad total de aterrizajes registrados (normales + emergencias).
     *
     * @return número total de aterrizajes
     */
    public long getCantAterrizajesTotal() {
        return cantAterrizajesTotal;
    }

    /**
     * Retorna la cantidad de despegues registrados en una pista específica.
     *
     * @param pista índice de la pista (0, 1, 2)
     * @return número de despegues en la pista, o 0 si el índice es inválido
     */
    public long getCantDespeguesPista(int pista) {
        if (pista < 0 || pista >= SimuladorAeropuerto.NUM_PISTAS) {
            return 0;
        }
        return cantDespeguesPorPista[pista];
    }
}




//_______________________________________________________________________________
//___________________________Heap________________________________________________
//_______________________________________________________________________________

package proyAeropuerto;

import java.util.ArrayList;

/**
 * Implementación de un heap máximo genérico.
 *
 * @param <E> tipo de elemento, debe implementar Comparable
 */
public class Heap<E extends Comparable<E>> {

    private ArrayList<E> list = new ArrayList<E>();

    /**
     * Crea un heap vacío.
     */
    public Heap() {
    }

    /**
     * Agrega un nuevo objeto al heap.
     *
     * @param newObject objeto a insertar
     */
    public void add(E newObject) {
        list.add(newObject);
        int currentIndex = list.size() - 1;

        while (currentIndex > 0) {
            int parentIndex = (currentIndex - 1) / 2;
            // Intercambia si el objeto actual es mayor que su padre
            if (list.get(currentIndex).compareTo(list.get(parentIndex)) > 0) {
                E temp = list.get(currentIndex);
                list.set(currentIndex, list.get(parentIndex));
                list.set(parentIndex, temp);
            } else {
                break; // El árbol ya es un heap
            }
            currentIndex = parentIndex;
        }
    }

    /**
     * Remueve y retorna la raíz del heap (el elemento de mayor prioridad).
     *
     * @return elemento en la raíz o null si el heap está vacío
     */
    public E remove() {
        if (list.size() == 0) {
            return null;
        }

        E removedObject = list.get(0);
        list.set(0, list.get(list.size() - 1));
        list.remove(list.size() - 1);

        int currentIndex = 0;

        while (currentIndex < list.size()) {
            int leftChildIndex = 2 * currentIndex + 1;
            int rightChildIndex = 2 * currentIndex + 2;

            // Encuentra el máximo entre los dos hijos
            if (leftChildIndex >= list.size()) {
                break; // El árbol es un heap
            }

            int maxIndex = leftChildIndex;

            if (rightChildIndex < list.size()) {
                if (list.get(maxIndex).compareTo(list.get(rightChildIndex)) < 0) {
                    maxIndex = rightChildIndex;
                }
            }

            // Intercambia si el nodo actual es menor que el mayor de sus hijos
            if (list.get(currentIndex).compareTo(list.get(maxIndex)) < 0) {
                E temp = list.get(maxIndex);
                list.set(maxIndex, list.get(currentIndex));
                list.set(currentIndex, temp);
                currentIndex = maxIndex;
            } else {
                break; // El árbol es un heap
            }
        }

        return removedObject;
    }

    /**
     * Retorna el número de elementos en el heap.
     *
     * @return tamaño del heap
     */
    public int getSize() {
        return list.size();
    }

    /**
     * Indica si el heap está vacío.
     *
     * @return true si no contiene elementos
     */
    public boolean isEmpty() {
        return list.isEmpty();
    }
}


//_______________________________________________________________________________
//___________________________Main________________________________________________
//_______________________________________________________________________________
package proyAeropuerto;

import javax.swing.SwingUtilities;

/**
 * Clase de arranque de la aplicación.
 */
public class Main {

    /**
     * Método principal. Crea y muestra la ventana de simulación.
     *
     * @param args argumentos de línea de comandos (no se usan)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                AeropuertoFrame frame = new AeropuertoFrame();
                frame.setVisible(true);
            }
        });
    }
}



//_______________________________________________________________________________
//___________________________MyPriorityQueue.java________________________________
//_______________________________________________________________________________

package proyAeropuerto;

/**
 * Cola de prioridad implementada sobre un Heap máximo.
 *
 * @param <E> tipo de elemento, debe implementar Comparable
 */
public class MyPriorityQueue<E extends Comparable<E>> {

    private Heap<E> heap = new Heap<E>();

    /**
     * Inserta un elemento en la cola de prioridad.
     *
     * @param newObject objeto a insertar
     */
    public void enqueue(E newObject) {
        heap.add(newObject);
    }

    /**
     * Extrae el elemento de mayor prioridad.
     *
     * @return elemento con mayor prioridad o null si la cola está vacía
     */
    public E dequeue() {
        return heap.remove();
    }

    /**
     * Retorna el número de elementos en la cola.
     *
     * @return tamaño de la cola
     */
    public int getSize() {
        return heap.getSize();
    }

    /**
     * Indica si la cola está vacía.
     *
     * @return true si no contiene elementos
     */
    public boolean isEmpty() {
        return heap.isEmpty();
    }
}



//_______________________________________________________________________________
//___________________________NivelEmergencia_____________________________________
//_______________________________________________________________________________

package proyAeropuerto;

/**
 * Enum que representa los niveles de emergencia de un avión.
 */
public enum NivelEmergencia {
    CATASTROFICA, // mayor prioridad
    GRAVE,
    LEVE          // menor prioridad
}


//_______________________________________________________________________________
//___________________________PanelSimulacion_____________________________________
//_______________________________________________________________________________

package proyAeropuerto;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;

import javax.swing.JPanel;

/**
 * Panel Swing encargado de mostrar una representación gráfica
 * simple de la simulación del aeropuerto.
 */
public class PanelSimulacion extends JPanel {

    private SimuladorAeropuerto simulador;

    /**
     * Asigna el simulador que debe visualizar este panel.
     *
     * @param simulador simulador de aeropuerto
     */
    public void setSimulador(SimuladorAeropuerto simulador) {
        this.simulador = simulador;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (simulador == null) {
            g.drawString("Configure y presione 'Iniciar simulación'.", 20, 30);
            return;
        }

        // Fondo
        g.setColor(new Color(230, 230, 230));
        g.fillRect(0, 0, getWidth(), getHeight());

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.drawString("Tiempo actual: " + simulador.getTiempoActual() + " min", 20, 30);

        // Dibujar pistas
        int baseY = 70;
        int altoPista = 40;
        int anchoPista = 220;
        int separacion = 20;

        Pista[] pistas = simulador.getPistas();

        for (int i = 0; i < pistas.length; i++) {
            int y = baseY + i * (altoPista + separacion);
            g.setColor(Color.DARK_GRAY);
            g.fillRect(50, y, anchoPista + 30, altoPista);

            g.setColor(Color.WHITE);
            g.drawString("Pista " + i, 60, y + 25);

            Avion a = pistas[i].getAvionActual();
            if (a != null) {
                g.setColor(Color.YELLOW);
                g.fillRect(110, y + 5, 185, altoPista - 8);
                g.setColor(Color.BLACK);
                g.drawString(a.getId(), 120, y + 20);
                g.drawString(tipoCorto(a), 120, y + 35);
            }
        }

        // Información de colas
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        int infoY = baseY + 3 * (altoPista + separacion) + 10;
        g.drawString("Cola emergencias: " + simulador.getTamanoColaEmergencias(), 50, infoY);
        g.drawString("Cola aterrizajes normales: " + simulador.getTamanoColaAterrizajes(), 50, infoY + 20);
        g.drawString("Cola despegues: " + simulador.getTamanoColaDespegues(), 50, infoY + 40);

        // Métricas
        Estadisticas est = simulador.getEstadisticas();
        int metX = 350;
        int metY = baseY;

        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.drawString("Métricas:", metX, metY);
        metY += 15;
        g.drawString(String.format("Promedio espera emergencias: %.2f min",
                est.getPromedioEsperaEmergencias()), metX, metY);
        metY += 15;
        g.drawString(String.format("Promedio espera aterrizajes (total): %.2f min",
                est.getPromedioEsperaAterrizajesTotal()), metX, metY);
        metY += 15;

        for (int i = 0; i < SimuladorAeropuerto.NUM_PISTAS; i++) {
            g.drawString(String.format("Pista %d - espera aterrizajes normales: %.2f min",
                    i, est.getPromedioEsperaAterrizajesNormalesPista(i)), metX, metY);
            metY += 15;
        }

        metY += 5;
        for (int i = 0; i < SimuladorAeropuerto.NUM_PISTAS; i++) {
            g.drawString(String.format("Pista %d - espera despegues: %.2f min",
                    i, est.getPromedioEsperaDespeguePista(i)), metX, metY);
            metY += 15;
        }

        metY += 5;
        for (int i = 0; i < SimuladorAeropuerto.NUM_PISTAS; i++) {
            g.drawString(String.format("Pista %d - servicio despegues: %.2f min",
                    i, est.getPromedioServicioDespeguePista(i)), metX, metY);
            metY += 15;
        }

        metY += 5;
        g.drawString(String.format("Servicio promedio aterrizajes (total): %.2f min",
                est.getPromedioServicioAterrizajesTotal()), metX, metY);
    }

    /**
     * Retorna una descripción corta del tipo de operación de un avión.
     *
     * @param a avión
     * @return texto corto para mostrar en la pista
     */
    private String tipoCorto(Avion a) {
        if (a.getTipoOperacion() == TipoOperacion.ATERRIZAJE_EMERGENCIA) {
            return "EMER (" + a.getNivelEmergencia() + ")";
        } else if (a.getTipoOperacion() == TipoOperacion.ATERRIZAJE_NORMAL) {
            return "ATERR.";
        } else {
            return "DESPEG.";
        }
    }
}


//_______________________________________________________________________________
//___________________________Pista_______________________________________________
//_______________________________________________________________________________

package proyAeropuerto;

/**
 * Clase que representa una pista de aterrizaje/despegue.
 */
public class Pista {

    private int id;
    private Avion avionActual;
    private int ocupadaHasta; // tiempo (minutos) hasta el cual la pista está ocupada

    /**
     * Crea una pista con un identificador.
     *
     * @param id identificador de la pista
     */
    public Pista(int id) {
        this.id = id;
        this.ocupadaHasta = 0;
    }

    public int getId() {
        return id;
    }

    public Avion getAvionActual() {
        return avionActual;
    }

    public int getOcupadaHasta() {
        return ocupadaHasta;
    }

    /**
     * Asigna un avión a esta pista.
     *
     * @param avion        avión a atender
     * @param tiempoActual tiempo actual de simulación
     * @param duracion     duración del servicio en minutos
     * @throws IllegalArgumentException si la pista no está libre o el avión es null
     */
    public void asignarAvion(Avion avion, int tiempoActual, int duracion) {
        if (avion == null) {
            throw new IllegalArgumentException("El avión no puede ser null");
        }
        if (!estaLibre(tiempoActual)) {
            throw new IllegalStateException("La pista no está libre en el tiempo actual");
        }
        this.avionActual = avion;
        avion.setIdPistaAsignada(id);
        avion.setTiempoEntradaPista(tiempoActual);
        int fin = tiempoActual + duracion;
        avion.setTiempoSalidaPista(fin);
        this.ocupadaHasta = fin;
    }

    /**
     * Indica si la pista está libre en el tiempo actual.
     *
     * @param tiempoActual tiempo de simulación
     * @return true si está libre
     */
    public boolean estaLibre(int tiempoActual) {
        return avionActual == null || tiempoActual >= ocupadaHasta;
    }

    /**
     * Libera la pista si corresponde y registra las estadísticas del avión atendido.
     *
     * @param tiempoActual tiempo de simulación
     * @param estadisticas objeto donde se acumulan métricas
     */
    public void liberarSiCorresponde(int tiempoActual, Estadisticas estadisticas) {
        if (avionActual != null && tiempoActual >= ocupadaHasta) {
            // Validar que los tiempos estén inicializados correctamente
            if (avionActual.getTiempoEntradaPista() >= 0 && avionActual.getTiempoSalidaPista() >= 0) {
                int espera = avionActual.getTiempoEntradaPista() - avionActual.getTiempoLlegadaSistema();
                int servicio = avionActual.getTiempoSalidaPista() - avionActual.getTiempoEntradaPista();
                // Asegurar que los valores no sean negativos (por seguridad)
                espera = Math.max(0, espera);
                servicio = Math.max(0, servicio);
                estadisticas.registrarFinalizacion(avionActual, espera, servicio, id);
            }
            avionActual = null;
            ocupadaHasta = 0; // Resetear para mantener consistencia
        }
    }
}



//_______________________________________________________________________________
//___________________________SimulacionAeropuerto________________________________
//_______________________________________________________________________________

package proyAeropuerto;

import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;

/**
 * Clase que encapsula la lógica de la simulación del aeropuerto.
 */
public class SimuladorAeropuerto {

    /** Paso de tiempo de la simulación (minutos). */
    public static final int DELTA_T = 10;
    
    /** Número de pistas en el aeropuerto. */
    public static final int NUM_PISTAS = 3;

    private int tiempoMaximo;
    private int tiempoActual;
    private boolean finalizada;

    private Pista[] pistas = new Pista[NUM_PISTAS];

    private ColaEmergencias colaEmergencias = new ColaEmergencias();
    private Queue<Avion> colaAterrizajes = new LinkedList<Avion>();
    private Queue<Avion> colaDespegues = new LinkedList<Avion>();

    private Estadisticas estadisticas = new Estadisticas();
    private Random random = new Random();

    private int contadorAviones = 1;

    /**
     * Crea un simulador para un tiempo máximo dado.
     *
     * @param tiempoMaximo tiempo máximo de simulación (minutos)
     */
    public SimuladorAeropuerto(int tiempoMaximo) {
        this.tiempoMaximo = tiempoMaximo;
        this.tiempoActual = 0;
        this.finalizada = false;
        for (int i = 0; i < NUM_PISTAS; i++) {
            pistas[i] = new Pista(i);
        }
    }

    /**
     * Ejecuta un paso de la simulación equivalente a DELTA_T minutos.
     */
    public void paso() {
        if (finalizada) {
            return;
        }

        // 1) Liberar pistas que hayan terminado en este instante
        for (int i = 0; i < pistas.length; i++) {
            pistas[i].liberarSiCorresponde(tiempoActual, estadisticas);
        }

        // 2) Generar llegadas de nuevos aviones en este intervalo
        generarLlegadas();

        // 3) Asignar aviones a pistas libres según prioridad
        asignarAvionesAPistas();

        // 4) Avanzar el tiempo
        tiempoActual += DELTA_T;
        if (tiempoActual > tiempoMaximo) {
            finalizada = true;
        }
    }

    /**
     * Genera llegadas aleatorias de aviones en el instante actual.
     * Se decide un número de aviones y su tipo de operación.
     */
    private void generarLlegadas() {
        // Cantidad de aviones que llegan en este intervalo (0..3)
        int cant = random.nextInt(4);

        for (int i = 0; i < cant; i++) {
            int tipo = random.nextInt(3); // 0: aterrizaje normal, 1: emergencia, 2: despegue
            Avion a;

            if (tipo == 0) {
                a = new Avion(generarIdAvion(), TipoOperacion.ATERRIZAJE_NORMAL,
                        null, tiempoActual);
                colaAterrizajes.add(a);
            } else if (tipo == 1) {
                NivelEmergencia nivel = generarNivelEmergencia();
                a = new Avion(generarIdAvion(), TipoOperacion.ATERRIZAJE_EMERGENCIA,
                        nivel, tiempoActual);
                colaEmergencias.encolar(a);
            } else {
                a = new Avion(generarIdAvion(), TipoOperacion.DESPEGUE,
                        null, tiempoActual);
                colaDespegues.add(a);
            }
        }
    }

    /**
     * Asigna aviones a las pistas disponibles respetando las prioridades:
     * primero emergencias, luego aterrizajes normales, finalmente despegues.
     */
    private void asignarAvionesAPistas() {
        for (int i = 0; i < pistas.length; i++) {
            Pista pista = pistas[i];
            if (!pista.estaLibre(tiempoActual)) {
                continue;
            }

            Avion siguiente = null;

            if (!colaEmergencias.estaVacia()) {
                siguiente = colaEmergencias.desencolar();
            } else if (!colaAterrizajes.isEmpty()) {
                siguiente = colaAterrizajes.poll();
            } else if (!colaDespegues.isEmpty()) {
                siguiente = colaDespegues.poll();
            }

            if (siguiente != null) {
                int duracion = obtenerDuracionServicio(siguiente);
                pista.asignarAvion(siguiente, tiempoActual, duracion);
            }
        }
    }

    /**
     * Obtiene la duración de servicio para un avión según su tipo.
     * Se usan valores aleatorios, pero garantizando que la emergencia
     * tiene mayor tiempo que un aterrizaje normal.
     *
     * @param avion avión a atender
     * @return duración del servicio en minutos
     */
    private int obtenerDuracionServicio(Avion avion) {
        if (avion.getTipoOperacion() == TipoOperacion.ATERRIZAJE_EMERGENCIA) {
            // Emergencia: entre 30 y 49 minutos
            return 30 + random.nextInt(20);
        } else if (avion.getTipoOperacion() == TipoOperacion.ATERRIZAJE_NORMAL) {
            // Aterrizaje normal: entre 10 y 24 minutos
            return 10 + random.nextInt(15);
        } else { // DESPEGUE
            // Despegue: entre 10 y 29 minutos
            return 10 + random.nextInt(20);
        }
    }

    /**
     * Genera un identificador simple para los aviones.
     *
     * @return id de avión
     */
    private String generarIdAvion() {
        String id = "A" + contadorAviones;
        contadorAviones++;
        return id;
    }

    /**
     * Genera un nivel de emergencia aleatorio.
     *
     * @return nivel de emergencia
     */
    private NivelEmergencia generarNivelEmergencia() {
        int v = random.nextInt(3);
        if (v == 0) {
            return NivelEmergencia.CATASTROFICA;
        } else if (v == 1) {
            return NivelEmergencia.GRAVE;
        } else {
            return NivelEmergencia.LEVE;
        }
    }

    public int getTiempoActual() {
        return tiempoActual;
    }

    public int getTiempoMaximo() {
        return tiempoMaximo;
    }

    public boolean isFinalizada() {
        return finalizada;
    }

    public Pista[] getPistas() {
        return pistas;
    }

    public int getTamanoColaEmergencias() {
        return colaEmergencias.tamano();
    }

    public int getTamanoColaAterrizajes() {
        return colaAterrizajes.size();
    }

    public int getTamanoColaDespegues() {
        return colaDespegues.size();
    }

    public Estadisticas getEstadisticas() {
        return estadisticas;
    }
}


//_______________________________________________________________________________
//___________________________TipoOperacion_______________________________________
//_______________________________________________________________________________

package proyAeropuerto;

/**
 * Enum que representa el tipo de operación que realiza un avión en el aeropuerto.
 */
public enum TipoOperacion {
    ATERRIZAJE_NORMAL,
    ATERRIZAJE_EMERGENCIA,
    DESPEGUE
}
