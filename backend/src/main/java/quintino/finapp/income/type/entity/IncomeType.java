package quintino.finapp.income.type.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "income_type")
public class IncomeType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Owner of the record. It never changes. */
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "nature", length = 10)
    private IncomeNature nature;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Required by JPA. */
    protected IncomeType() {
    }

    public IncomeType(Long userId, String name, IncomeNature nature, Instant createdAt) {
        this.userId = userId;
        this.name = name;
        this.nature = nature;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /** Null when the nature was not informed. */
    public IncomeNature getNature() {
        return nature;
    }

    public void setNature(IncomeNature nature) {
        this.nature = nature;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

}
