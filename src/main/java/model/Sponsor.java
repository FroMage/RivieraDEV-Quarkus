package model;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Blob;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.imageio.ImageIO;

import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.URL;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.annotation.Nullable;
import jakarta.data.repository.OrderBy;
import jakarta.data.repository.First;
import jakarta.data.repository.Query;
import jakarta.data.repository.Find;
import io.quarkus.logging.Log;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.validation.constraints.NotBlank;

@Entity
public class Sponsor extends ManagedEntity implements Comparable<Sponsor> {
	@NotBlank
	public String company;
	@JdbcTypeCode(Types.LONGVARCHAR)
	@NotBlank
	@Length(max = 10000)
	public String about;
	@JdbcTypeCode(Types.LONGVARCHAR)
	@NotBlank
	@Length(max = 10000)
	public String aboutEN;
	@URL
	public String companyURL;
	@URL
	public String otherURL;
	public String twitterAccount;
	public String linkedInAccount;

	@NotNull
	@Enumerated(EnumType.STRING)
	public SponsorShip level;
	
	public Blob logo;
	
	// set on save/create
	public Integer width, height;
	public Date lastUpdated;

	@jakarta.persistence.OneToOne(mappedBy = "sponsor", cascade = jakarta.persistence.CascadeType.REMOVE)
	public BufferPost bufferPost;

	@PreUpdate
	@PrePersist
	public void prePersist() {
		updateImageSizes();
		lastUpdated = Date.from(Instant.now());
	}
	
	private void updateImageSizes() {
		if(logo != null){
			try (InputStream is = logo.getBinaryStream()) {
				BufferedImage image = ImageIO.read(is);
				this.width = image.getWidth();
				this.height = image.getHeight();
				image.flush();
			} catch (IOException e) {
				Log.error("Failed to read image", e);
			} catch (SQLException e) {
				Log.error("Failed to read image", e);
			}
		}
	}

	@Override
	public String toString() {
		return company;
	}
	
	@Override
	public int compareTo(Sponsor other) {
		int ret = level.compareTo(other.level);
		if(ret != 0)
			return ret;
		return company.compareTo(other.company);
	}
	
	public int getWidth(int surface, int maxSide){
		if(width == null)
			return 0;
		int biggerSide = Math.max(width, height);
		float sizeFactor = (float)maxSide / biggerSide;
		float area = width * height * sizeFactor * sizeFactor;
		float areaFactor = Math.min(1, (float)surface / area);
		return (int)Math.floor(width * sizeFactor * areaFactor);
	}

	public int getHeight(int surface, int maxSide){
		if(height == null)
			return 0;
		int biggerSide = Math.max(width, height);
		float sizeFactor = (float)maxSide / biggerSide;
		float area = width * height * sizeFactor * sizeFactor;
		float areaFactor = Math.min(1, (float)surface / area);
		return (int)Math.floor(height * sizeFactor * areaFactor);
	}

    public static class SponsorsToDisplay {
        private Map<SponsorShip, List<Sponsor>> sponsors;
        private List<Sponsor> sponsorsPreviousYears;

        public SponsorsToDisplay(Map<SponsorShip, List<Sponsor>> sponsors, List<Sponsor> sponsorsPreviousYears) {
            this.sponsors = sponsors;
            this.sponsorsPreviousYears = sponsorsPreviousYears;
        }

        public Map<SponsorShip, List<Sponsor>> getSponsors() {
            return this.sponsors;
        }

        public List<Sponsor> getSponsorsPreviousYears() {
            return this.sponsorsPreviousYears;
        }
    }

    public interface Repo extends ManagedRepository<Sponsor> {

        default SponsorsToDisplay getSponsorsToDisplay() {
            boolean mustDisplaySponsorsPreviousYears = true;
    
            Map<SponsorShip, List<Sponsor>> sponsors = new TreeMap<SponsorShip, List<Sponsor>>();
            for (SponsorShip sponsorShip : SponsorShip.values()) {
                if (sponsorShip != SponsorShip.PreviousYears) {
                    List<Sponsor> sponsorsBySponsorShip = findByLevel(sponsorShip);
                    if (sponsorsBySponsorShip != null && sponsorsBySponsorShip.size() > 0) {
                        mustDisplaySponsorsPreviousYears = false;
                        Collections.sort(sponsorsBySponsorShip);
                        sponsors.put(sponsorShip, sponsorsBySponsorShip);
                    }
                }
            }
    
            List<Sponsor> sponsorsPreviousYears = null;
            if (mustDisplaySponsorsPreviousYears) {
                sponsorsPreviousYears = findByLevel(SponsorShip.PreviousYears);
                Collections.sort(sponsorsPreviousYears);
            }
    
            return new SponsorsToDisplay(sponsors, sponsorsPreviousYears);
        }

        @Find
        List<Sponsor> findByLevel(SponsorShip level);

        @Find
        @OrderBy("company")
        List<Sponsor> findAllOrderedByCompany();

        /** Next sponsor (other than previous years') not yet scheduled on Buffer. */
        @Query("where bufferPost is null and level != model.SponsorShip.PreviousYears")
        @OrderBy("id")
        @Nullable Sponsor findNextWithoutBufferPost();

        /** Sponsors eligible for Buffer posts (all but previous years'). */
        @Query("select count(*) from Sponsor where level != model.SponsorShip.PreviousYears")
        long countForBuffer();

        @Query("select count(*) from Sponsor where bufferPost is not null and level != model.SponsorShip.PreviousYears")
        long countWithBufferPost();

        @Query("select count(*) from Sponsor where bufferPost is null and level != model.SponsorShip.PreviousYears")
        long countWithoutBufferPost();
    }
}
