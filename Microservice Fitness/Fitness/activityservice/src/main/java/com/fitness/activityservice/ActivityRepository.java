package com.fitness.activityservice;
import com.fitness.activityservice.model.Actvity;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityRepository extends MongoRepository<Actvity,String> {
    List<Actvity> findByUserId(String userId);
}
