package com.sab.questrooms.persistence.contract;

import com.sab.questrooms.persistence.entity.ClientProfile;
import java.util.List;
import java.util.Optional;

public interface ClientProfileRepository {
    Optional<ClientProfile> findByEmailIgnoreCase(String email);

    Optional<ClientProfile> findById(int id);

    List<ClientProfile> findAllOrderByName();

    ClientProfile save(ClientProfile g);

    void deleteById(int id);

    int countActiveBookingsForGuest(int clientId);
}
