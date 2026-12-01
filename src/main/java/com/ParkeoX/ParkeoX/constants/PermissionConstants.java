package com.ParkeoX.ParkeoX.constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Catalogo de permisos "modulo.accion". Para agregar un modulo o accion basta con sumarlo en MODULOS:
 * al arrancar se crea en la base de datos (PermissionService.sincronizar) y aparece en "Roles y permisos".
 * En los controladores se valida con @PreAuthorize("hasAnyAuthority('tarifas.crear','SUPERADMIN')").
 * Mantener sincronizado con src/app/core/constants/permisos.ts del frontend.
 *
 * No hay permisos para Empresas, Licencias de todas las empresas, Usuarios de la plataforma ni
 * Roles y permisos: son exclusivos del SUPERADMIN (darlos romperia el aislamiento entre empresas
 * o permitiria que un rol se otorgue a si mismo mas permisos).
 */
public final class PermissionConstants {

    private PermissionConstants() {}

    public static final String SUPERADMIN = "SUPERADMIN";

    /** Roles base del sistema: no se pueden renombrar ni eliminar. */
    public static final Set<String> ROLES_SISTEMA = Set.of(SUPERADMIN, "ADMIN", "USER");

    public record Def(String code, String module, String description) {}

    private record Modulo(String codigo, String nombre, String[][] acciones) {}

    private static String[][] crud(String que) {
        return new String[][]{
                {"ver", "Ver " + que},
                {"crear", "Crear " + que},
                {"editar", "Editar " + que},
                {"eliminar", "Eliminar " + que}
        };
    }

    /** Orden = orden en pantalla. */
    private static final List<Modulo> MODULOS = List.of(
            // ---- Operacion de la empresa ----
            new Modulo("dashboard", "Dashboard", new String[][]{{"ver", "Ver el resumen del parqueadero"}}),
            new Modulo("tickets", "Tickets", new String[][]{
                    {"ver", "Ver tickets"}, {"crear", "Registrar ingresos"},
                    {"cobrar", "Cobrar y cerrar tickets"}, {"eliminar", "Eliminar tickets"}}),
            new Modulo("cuentas", "Cuentas", new String[][]{{"ver", "Ver ventas realizadas"}, {"arqueo", "Hacer arqueo de caja"}}),
            new Modulo("personal", "Personal", crud("usuarios de la empresa")),
            new Modulo("licencia", "Licencia", new String[][]{{"ver", "Ver la licencia de la empresa"}, {"renovar", "Solicitar renovacion"}}),
            new Modulo("reportes", "Reportes", new String[][]{{"ver", "Ver reportes"}, {"exportar", "Descargar reportes en PDF"}}),
            new Modulo("actividad", "Actividad", new String[][]{{"ver", "Ver el registro de actividad"}}),
            new Modulo("configuracion", "Configuracion", new String[][]{
                    {"ver", "Ver configuracion y perfil propio"}, {"empresa", "Editar los datos de la empresa"}}),
            // ---- Tarifas (de la propia empresa; el SUPERADMIN, de todas) ----
            new Modulo("tarifas", "Tarifas", crud("tarifas")),
            // ---- Catalogos globales ----
            new Modulo("marcas", "Marcas", crud("marcas")),
            new Modulo("tipos_vehiculo", "Tipos de vehiculo", crud("tipos de vehiculo")),
            new Modulo("tipos_licencia", "Tipos de licencia", crud("tipos de licencia")),
            new Modulo("metodos_pago", "Metodos de pago", crud("metodos de pago"))
    );

    public static final List<Def> CATALOGO;

    static {
        List<Def> lista = new ArrayList<>();
        for (Modulo m : MODULOS) {
            for (String[] a : m.acciones()) {
                lista.add(new Def(m.codigo() + "." + a[0], m.nombre(), a[1]));
            }
        }
        CATALOGO = Collections.unmodifiableList(lista);
    }

    /** Permisos con los que nacen los roles base (se asignan una sola vez; luego los gestiona el SuperAdmin). */
    public static final Map<String, Set<String>> POR_DEFECTO = Map.of(
            "ADMIN", Set.of(
                    "dashboard.ver", "cuentas.ver", "cuentas.arqueo",
                    "tickets.ver", "tickets.crear", "tickets.cobrar", "tickets.eliminar",
                    "personal.ver", "personal.crear", "personal.editar", "personal.eliminar",
                    "licencia.ver", "licencia.renovar", "reportes.ver", "reportes.exportar",
                    "actividad.ver", "configuracion.ver", "configuracion.empresa"),
            "USER", Set.of(
                    "dashboard.ver", "tickets.ver", "tickets.crear", "tickets.cobrar", "configuracion.ver")
    );
}
