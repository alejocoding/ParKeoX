package com.ParkeoX.ParkeoX.controllers.tickets;

import com.ParkeoX.ParkeoX.repository.tariffRepository.TariffRepository;
import com.ParkeoX.ParkeoX.repository.ticketsRepository.TicketsRepository;
import com.ParkeoX.ParkeoX.models.Tickets;
import com.ParkeoX.ParkeoX.models.Tariff;
import com.ParkeoX.ParkeoX.exceptions.NotFoundException;
import com.ParkeoX.ParkeoX.security.permissions.AlcanceEmpresa;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;


import com.ParkeoX.ParkeoX.DTO.request.ticketsDTO.TicketsRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.ticketsDTO.TicketsResponseDTO;
import com.ParkeoX.ParkeoX.services.tickets.ITicketService;
import com.ParkeoX.ParkeoX.services.tickets.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("advanced/ticket")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class TicketsController {


    private final ITicketService ticketService;
    private final AlcanceEmpresa alcance;
    private final TicketsRepository ticketsRepository;
    private final TariffRepository tariffRepository;

    /** El ticket debe ser de la empresa del usuario (por su tarifa). 404 si no existe. */
    private void exigirTicketPropio(Long id, Authentication auth) {
        if (alcance.esSuperAdmin(auth)) return;
        Tickets t = ticketsRepository.findById(id).orElseThrow(() -> new NotFoundException("Ticket not found"));
        alcance.exigirEmpresa(t.getTariff() != null ? t.getTariff().getCompany() : null, auth);
    }

    /** La tarifa usada debe ser de la empresa del usuario. */
    private void exigirTarifaPropia(Long tariffId, Authentication auth) {
        if (alcance.esSuperAdmin(auth) || tariffId == null) return;
        Tariff tarifa = tariffRepository.findById(tariffId).orElseThrow(() -> new NotFoundException("Tariff not found"));
        alcance.exigirEmpresa(tarifa.getCompany(), auth);
    }

    @GetMapping
    public ResponseEntity<List<TicketsResponseDTO>> getAll(Authentication authentication) {
        // cada empresa ve solo sus tickets; el SUPERADMIN ve todos
        if (alcance.esSuperAdmin(authentication)) {
            return ResponseEntity.ok().body(ticketService.findAll());
        }
        return ResponseEntity.ok().body(ticketService.findByCompany(alcance.empresa(authentication).getId()));
    }


    @PostMapping
    @PreAuthorize("hasAnyAuthority('tickets.crear','SUPERADMIN')")
    public ResponseEntity<TicketsRequestDTO> create(@RequestBody TicketsRequestDTO ticketsRequestDTO, Authentication authentication) {
        exigirTarifaPropia(ticketsRequestDTO.getTariff(), authentication);
        // el ticket queda a nombre de quien lo registra (no de un correo enviado por el cliente)
        if (!alcance.esSuperAdmin(authentication)) ticketsRequestDTO.setEmail(authentication.getName());
        TicketsRequestDTO ticket = ticketService.createTicket(ticketsRequestDTO);
        return ResponseEntity.created(URI.create("/tickets")).body(ticket);
    }

    @PostMapping("/close/{ticketId}")
    @PreAuthorize("hasAnyAuthority('tickets.cobrar','SUPERADMIN')")
    public ResponseEntity<TicketsRequestDTO> closeTicket(@PathVariable Long ticketId, Authentication authentication) {
        exigirTicketPropio(ticketId, authentication);
        TicketsRequestDTO ticket = ticketService.cerrarTicket(ticketId);
        return ResponseEntity.ok().body(ticket);
    }


    @PutMapping("/{ticketId}")
    @PreAuthorize("hasAnyAuthority('tickets.cobrar','SUPERADMIN')")
    public ResponseEntity<TicketsRequestDTO>  update(@PathVariable Long ticketId, @RequestBody TicketsRequestDTO ticketsRequestDTO,
                                                     Authentication authentication) {
        exigirTicketPropio(ticketId, authentication);
        exigirTarifaPropia(ticketsRequestDTO.getTariff(), authentication);
        TicketsRequestDTO ticket = ticketService.updateTicket(ticketId, ticketsRequestDTO);
        return ResponseEntity.ok().body(ticket);
    }

     @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('tickets.eliminar','SUPERADMIN')")
    public ResponseEntity<TicketsRequestDTO>  delete(@PathVariable Long id, Authentication authentication) {
        exigirTicketPropio(id, authentication);
        ticketService.deleteTicket(id);
        return ResponseEntity.noContent().build();
     }

}
