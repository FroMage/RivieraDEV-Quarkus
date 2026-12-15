package model;

import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.validator.constraints.Length;

import io.quarkiverse.renarde.util.I18N;
import io.quarkus.arc.Arc;
import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.annotation.Nullable;
import jakarta.data.repository.OrderBy;
import jakarta.data.repository.Query;
import jakarta.data.repository.First;
import jakarta.data.repository.Find;
import jakarta.validation.constraints.NotNull;

@Entity
public class Talk extends ManagedEntity implements Comparable<Talk> {

	@ManyToOne
	public Slot slot;

	// At least one title must be filled
	public String titleEN;
	public String titleFR;
	
	// At least one description must be filled
	@JdbcTypeCode(Types.LONGVARCHAR)
	@Length(max = 10000)
	public String descriptionEN;

	@JdbcTypeCode(Types.LONGVARCHAR)
	@Length(max = 10000)
	public String descriptionFR; 
	
	@ManyToOne
	public Track track;
	
	@NotNull
	@Enumerated(EnumType.STRING)
	public BreakType isBreak;

	@NotNull
	@Enumerated(EnumType.STRING)
	public Language language;

	@Enumerated(EnumType.STRING)
	public Level level;

	@ManyToOne
	public TalkTheme theme;

	@ManyToOne
	public TalkType type;

	public String slidesUrl;

	public String slidesSecret;

	public Integer nbLikes = 0;

	// the cfp app id, if imported
    public String importId;

	@OneToOne(mappedBy = "talk", cascade = jakarta.persistence.CascadeType.REMOVE)
	public BufferPost bufferPost;

	// Permet de cacher ce talk dans la page qui liste les talks.
	// (Ex: 'Keynote des Orga', 'Accueil', etc...)
	public boolean isHiddenInTalksPage;

    @JoinTable(
            name="talk_speaker",
            joinColumns=@JoinColumn(name="talk_id"),
            inverseJoinColumns=@JoinColumn(name="speakers_id")
        )
	@ManyToMany
	public List<Speaker> speakers = new ArrayList<Speaker>();
	
	// used for HTTP caching of the banner
	public Date lastUpdated;

    @PrePersist
    public void prePersist() {
        if (slidesSecret == null) {
            slidesSecret = UUID.randomUUID().toString();
        }
        lastUpdated = Date.from(Instant.now());
    }

	@PreUpdate
	public void preUpdate() {
		lastUpdated = Date.from(Instant.now());
	}

    public String getFeedbackUrl() {
    	return Configuration_.repo().getFeedbackUrl(id);
    }

	public String getTitle() {
		String displayedTitle = "";

        if (Arc.container().instance(I18N.class).get().get().equals("en")) { // English
			if (titleEN != null && titleEN.length() > 0) {
				displayedTitle = titleEN;
			} 
			else if (titleFR != null && titleFR.length() > 0) {
				displayedTitle = titleFR;
			}
		}
		else { // French
			if (titleFR != null && titleFR.length() > 0) {
				displayedTitle = titleFR;
			}
			else if (titleEN != null && titleEN.length() > 0) {
				displayedTitle = titleEN;
			} 
		}
		return displayedTitle;
	}

	public String getDescription() {
		String displayedDescription = "";

        if (Arc.container().instance(I18N.class).get().get().equals("en")) { // English
			if (descriptionEN != null && descriptionEN.length() > 0) {
				displayedDescription = descriptionEN;
			} 
			else if (descriptionFR != null && descriptionFR.length() > 0) {
				displayedDescription = descriptionFR;
			}
		}
		else { // French
			if (descriptionFR != null && descriptionFR.length() > 0) {
				displayedDescription = descriptionFR;
			}
			else if (descriptionEN != null && descriptionEN.length() > 0) {
				displayedDescription = descriptionEN;
			} 
		}
		return displayedDescription;
	}

	@Override
	public String toString() {
		return (slot != null ? slot : "no slot") 
		        + " "
		        + (track != null ? track : "All tracks")
				+ ": " + getTitle() 
				+ (speakers.size() > 0 ? " (" + speakers.stream().map(f -> f.toString()).collect(Collectors.joining(", ")) + ")" : "");
	}

	public int compareTo(Talk other){
		return this.getTitle().compareTo(other.getTitle());
	}

	public void like(){
		if(this.nbLikes == null){
			this.nbLikes = 0;
		}
		this.nbLikes++;
	}

	public void unlike(){
		if(this.nbLikes == null){
			this.nbLikes = 0;
		}
		else if(this.nbLikes > 0){
			this.nbLikes--;
		}
	}

    public interface Repo extends ManagedRepository<Talk> {
    	@Find @First
    	@Nullable Talk findByTitleEN(String titleEN);

    	@Query("select count(*) from Talk where titleEN = :titleEN")
    	long countByTitleEN(String titleEN);



    	@Query("select distinct talk.track from Talk talk left join talk.slot as slot where cast(slot.startDate as date) = cast(:day as date)")
    	List<Track> findTracksPerDay(Date day);

    	@Query("where track is null and isBreak = model.BreakType.NotABreak and isHiddenInTalksPage = false")
    	List<Talk> findKeynotes();

    	@Find @First
    	@Nullable Talk findBySlidesSecret(String slidesSecret);

    	@Find @First
    	@Nullable Talk findByImportId(String importId);

    	@Query("where isHiddenInTalksPage = false")
    	List<Talk> findVisibleInTalksPage();

    	/** All talks which are not breaks. */
    	@Query("where isBreak = model.BreakType.NotABreak")
    	List<Talk> findNotBreaks();

    	@Query("where isBreak = model.BreakType.NotABreak and slidesUrl is null")
    	List<Talk> findNotBreaksWithoutSlides();

    	/** Next talk not yet scheduled on Buffer. */
    	@Query("where bufferPost is null")
    	@OrderBy("id")
    	@First
    	@Nullable Talk findNextWithoutBufferPost();

    	@Query("select count(*) from Talk where bufferPost is not null")
    	long countWithBufferPost();

    	@Query("select count(*) from Talk where bufferPost is null")
    	long countWithoutBufferPost();
    }
}
