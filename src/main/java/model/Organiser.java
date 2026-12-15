package model;

import java.sql.Blob;
import java.sql.Types;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.URL;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.data.repository.OrderBy;
import jakarta.data.repository.Find;
import jakarta.data.repository.Query;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

@Entity
public class Organiser extends ManagedEntity {
	public String firstName;
	@NotEmpty
	public String lastName;
	public String title;
	@JdbcTypeCode(Types.LONGVARCHAR)
	@NotBlank
	@Length(max = 10000)
	public String biography;
	public String company;
	@URL
	public String companyURL;
	@URL
	public String blogURL;
	public String twitterAccount;
	public String linkedInAccount;
	public String githubAccount;
	
	public Blob photo;

	public boolean orga;
	public boolean cfp;

	public Date lastUpdated;

	@PreUpdate
	@PrePersist
	public void prePersist() {
		lastUpdated = Date.from(Instant.now());
	}

	@Override
	public String toString() {
		return firstName+" "+lastName;
	}

    public interface Repo extends ManagedRepository<Organiser> {

    	@Query("where orga = true")
    	@OrderBy("firstName")
    	@OrderBy("lastName")
    	List<Organiser> organisers();

    	@Query("where cfp = true")
    	@OrderBy("firstName")
    	@OrderBy("lastName")
    	List<Organiser> cfp();

    	@Find
    	@OrderBy("lastName")
    	@OrderBy("firstName")
    	List<Organiser> findAllOrderedByLastName();
    }
}
