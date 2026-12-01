package com.ParkeoX.ParkeoX.repository.ticketsRepository;

import java.util.List;
import com.ParkeoX.ParkeoX.models.Tickets;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketsRepository extends JpaRepository<Tickets,Long> {

    /** Tickets de una empresa (la empresa del ticket es la de su tarifa). */
    List<Tickets> findByTariff_Company_Id(Long companyId);
}
