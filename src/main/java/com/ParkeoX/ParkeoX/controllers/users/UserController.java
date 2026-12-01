package com.ParkeoX.ParkeoX.controllers.users;

import com.ParkeoX.ParkeoX.DTO.request.usersDTO.UserRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.usersDTO.UserResponseDTO;
import com.ParkeoX.ParkeoX.security.permissions.GestionUsuariosPolicy;
import com.ParkeoX.ParkeoX.services.users.IUserService;
import com.ParkeoX.ParkeoX.services.users.UserService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/basics/users")
@AllArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class UserController {

    private final  IUserService userService;
    private final GestionUsuariosPolicy politica;

    /** Todos los usuarios de la plataforma: solo SUPERADMIN. */
    @GetMapping
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<Page<UserResponseDTO>> getAllUsers(@RequestParam(defaultValue = "0") int page,
                                                             @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok().body(userService.findAll(page, size));
    }

    @GetMapping("/company/{nit}")
    public ResponseEntity<List<UserResponseDTO>> getUsersByCompany(@PathVariable String nit, Authentication authentication) {
        politica.validarVerEmpresa(nit, authentication);
        return ResponseEntity.ok().body(userService.findByCompany(nit));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('personal.crear','SUPERADMIN')")
    public ResponseEntity<UserResponseDTO> createUser(@RequestBody UserRequestDTO userRequestDTO, Authentication authentication) {
        politica.validarCrear(userRequestDTO, authentication);
        UserResponseDTO User = userService.createUser(userRequestDTO);
        return ResponseEntity.created(URI.create("/users")).body(User);
    }

    @PutMapping("/{cedula}")
    @PreAuthorize("hasAnyAuthority('personal.editar','SUPERADMIN') or @seguridad.esMismoUsuario(#cedula, authentication)")
    public ResponseEntity<UserResponseDTO> updateUser(@PathVariable String cedula, @RequestBody UserRequestDTO userRequestDTO,
                                                      Authentication authentication) {
        // Quien solo edita su propio perfil (sin permiso personal.editar) no puede cambiarse
        // el rol, la empresa ni el estado: evita que un usuario se otorgue mas privilegios.
        boolean gestionaPersonal = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("personal.editar") || a.getAuthority().equals("SUPERADMIN"));
        if (!gestionaPersonal) {
            userRequestDTO.setRole(null);
            userRequestDTO.setCompany(null);
            userRequestDTO.setStatus(null);
        }
        politica.validarEditar(cedula, userRequestDTO, authentication);
        return ResponseEntity.ok(userService.updateUser(cedula, userRequestDTO));
    }

    @DeleteMapping("/{cedula}")
    @PreAuthorize("hasAnyAuthority('personal.eliminar','SUPERADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable String cedula, Authentication authentication) {
        politica.validarEliminar(cedula, authentication);
        userService.deleteUser(cedula);
        return ResponseEntity.noContent().build();
    }

}
