package com.cvm.repository;

import com.cvm.model.Mina;
import com.cvm.model.Minero;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface MinaRepository extends MongoRepository<Mina, String> {
    List<Mina> findBySectorMineroId(String sectorMineroId);

}