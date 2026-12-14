package model;

import java.sql.Blob;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.URL;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.validation.constraints.NotBlank;

@Entity
public class Speaker extends ManagedEntity implements Comparable<Speaker> {
	public String firstName;
	@NotBlank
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

	public String email;

	public Blob photo;
	
	// the cfp app id, if imported
	// no longer used
    public String importId;

	/** Est-ce que ce speaker mérite d'être sur la page d'accueil ? */
	public boolean star;

	@ManyToMany(mappedBy = "speakers")
	public List<Talk> talks = new ArrayList<Talk>();
    
	public String phone;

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

	@Override
	public int compareTo(Speaker o) {
		return toString().compareTo(o.toString());
	}
	public String getTalksForTwitter() {
		StringBuilder talksTwitter= new StringBuilder();
		for(Talk talk : talks){
			talksTwitter.append("🎙️«").append(talk.getTitle()).append("»\n");
		}
		return talksTwitter.toString();
	}

    public interface Repo extends ManagedRepository<Speaker> {

    	default List<Speaker> findAllOrderedByLastName() {
    		return list("ORDER BY lastName, firstName");
    	}

    	default List<Speaker> findAllOrderedByFirstName() {
    		return list("ORDER BY firstName, lastName");
    	}

    	default List<Speaker> findStars() {
    		return list("star = true ORDER BY lastName, firstName");
    	}

    	default Speaker findByEmail(String email) {
    		return find("email", email).firstResult();
    	}
    }
}
