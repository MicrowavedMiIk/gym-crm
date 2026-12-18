package com.gymcrm.repository;

import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.model.Training;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Repository
public class TrainingRepository {

    private static final String SELECT = "select tg from Training tg "
            + "join fetch tg.trainee te join fetch te.user teu "
            + "join fetch tg.trainer tr join fetch tr.user tru "
            + "join fetch tg.trainingType ty ";

    /** Matches "John", "Smith", "John Smith" and "Smith John", ignoring case and extra spaces. */
    private static final String NAME_MATCH = "(lower(%1$s.firstName) = :%2$s or lower(%1$s.lastName) = :%2$s"
            + " or lower(concat(%1$s.firstName, ' ', %1$s.lastName)) = :%2$s"
            + " or lower(concat(%1$s.lastName, ' ', %1$s.firstName)) = :%2$s)";

    @PersistenceContext
    private EntityManager em;

    public Training save(Training training) {
        em.persist(training);
        return training;
    }

    public List<Training> findForTrainee(String traineeUsername, TraineeTrainingCriteria criteria) {
        StringBuilder jpql = new StringBuilder(SELECT).append("where teu.username = :username");
        Map<String, Object> params = new HashMap<>();
        params.put("username", traineeUsername);
        addDateRange(jpql, params, criteria.from(), criteria.to());
        if (hasText(criteria.trainerName())) {
            jpql.append(" and ").append(NAME_MATCH.formatted("tru", "trainerName"));
            params.put("trainerName", lower(criteria.trainerName()));
        }
        if (hasText(criteria.trainingType())) {
            jpql.append(" and lower(ty.name) = :trainingType");
            params.put("trainingType", lower(criteria.trainingType()));
        }
        return run(jpql, params);
    }

    public List<Training> findForTrainer(String trainerUsername, TrainerTrainingCriteria criteria) {
        StringBuilder jpql = new StringBuilder(SELECT).append("where tru.username = :username");
        Map<String, Object> params = new HashMap<>();
        params.put("username", trainerUsername);
        addDateRange(jpql, params, criteria.from(), criteria.to());
        if (hasText(criteria.traineeName())) {
            jpql.append(" and ").append(NAME_MATCH.formatted("teu", "traineeName"));
            params.put("traineeName", lower(criteria.traineeName()));
        }
        return run(jpql, params);
    }

    private void addDateRange(StringBuilder jpql, Map<String, Object> params, LocalDate from, LocalDate to) {
        if (from != null) {
            jpql.append(" and tg.trainingDate >= :from");
            params.put("from", from);
        }
        if (to != null) {
            jpql.append(" and tg.trainingDate <= :to");
            params.put("to", to);
        }
    }

    private List<Training> run(StringBuilder jpql, Map<String, Object> params) {
        jpql.append(" order by tg.trainingDate, tg.id");
        TypedQuery<Training> query = em.createQuery(jpql.toString(), Training.class);
        params.forEach(query::setParameter);
        return query.getResultList();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String lower(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
