package model;

import java.util.List;
import java.sql.Blob;
import java.time.Instant;
import java.util.Date;

import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.data.repository.OrderBy;
import jakarta.data.repository.Find;

@Entity
public class PreviousSpeaker extends ManagedEntity implements Comparable<PreviousSpeaker> {

	@NotBlank
	public String firstName;

	@NotBlank
	public String lastName;
	
	@NotBlank
	public String company;
	
	public Blob photo;
	public Date lastUpdated;

	/* La dernière année à laquelle l'orateur a participé au RivieraDEV */
	@NotNull
	public Integer year;
	
	@PreUpdate
	@PrePersist
	public void prePersist() {
		lastUpdated = Date.from(Instant.now());
	}
	
	@Override
	public String toString() {
		return firstName+" "+lastName;
	}

	@Override
	public int compareTo(PreviousSpeaker o) {
		return toString().compareTo(o.toString());
	}

    public interface Repo extends ManagedRepository<PreviousSpeaker> {

    	@Find
    	@OrderBy("lastName")
    	@OrderBy("firstName")
    	List<PreviousSpeaker> findAllOrderedByLastName();
    }
}
