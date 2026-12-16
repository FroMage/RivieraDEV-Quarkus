package model;

import java.util.ArrayList;
import java.util.List;

import io.quarkiverse.renarde.util.I18N;
import io.quarkus.arc.Arc;
import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.annotation.Nullable;
import jakarta.data.repository.Query;
import jakarta.data.repository.First;
import jakarta.data.repository.Find;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotBlank;

@Entity
public class TalkType extends ManagedEntity implements Comparable<TalkType>{
	
	@NotBlank
	public String typeEN;

    public String typeFR;
    
	@OneToMany(mappedBy = "type")
	public List<Talk> talks = new ArrayList<Talk>();
	
	// the cfp app id, if imported
    public String importId;

	@Override
	public String toString(){
        if (typeFR == null || Arc.container().instance(I18N.class).get().get().equals("en")) { // English
            return typeEN;
        }
		return typeFR;
	}

	@Override
	public int compareTo(TalkType other) {
		return typeEN.compareTo(other.typeEN);
	}

    public interface Repo extends ManagedRepository<TalkType> {
    	@Query("select count(*) from TalkType where typeEN = :typeEN")
    	long countByTypeEN(String typeEN);



    	@Query("select distinct talk.type from Talk talk")
    	List<TalkType> findUsedTypes();

    	@Find @First
    	@Nullable TalkType findByTypeEN(String typeEN);
    }
}
