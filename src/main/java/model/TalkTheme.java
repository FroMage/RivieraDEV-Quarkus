package model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.annotation.Nullable;
import jakarta.data.repository.Query;
import jakarta.data.repository.First;
import jakarta.data.repository.Find;

@Entity
public class TalkTheme extends ManagedEntity implements Comparable<TalkTheme>{
	
	@NotBlank
	public String theme;
	
	@NotNull
	@Enumerated(EnumType.STRING)
	public TalkThemeColor color;

	@OneToMany(mappedBy = "theme")
	public List<Talk> talks = new ArrayList<Talk>();
	
	// the cfp app id, if imported
	public String importId;
	
	@Override
	public String toString(){
		return theme;
	}

	@Override
	public int compareTo(TalkTheme other) {
		return theme.compareTo(other.theme);
	}

    public interface Repo extends ManagedRepository<TalkTheme> {
    	@Query("select count(*) from TalkTheme where theme = :theme")
    	long countByTheme(String theme);



    	@Query("select distinct talk.theme from Talk talk")
    	List<TalkTheme> findUsedThemes();

    	@Find @First
    	@Nullable TalkTheme findByTheme(String theme);
    }
}
