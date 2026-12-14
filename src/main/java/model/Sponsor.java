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

        default List<Sponsor> findByLevel(SponsorShip level) {
            return list("level", level);
        }

        default List<Sponsor> findAllOrderedByCompany() {
            return list("ORDER BY company");
        }

        /** Next sponsor (other than previous years') not yet scheduled on Buffer. */
        default Sponsor findNextWithoutBufferPost() {
            return find("bufferPost IS NULL AND level != ?1 ORDER BY id", SponsorShip.PreviousYears).firstResult();
        }

        /** Sponsors eligible for Buffer posts (all but previous years'). */
        default long countForBuffer() {
            return count("level != ?1", SponsorShip.PreviousYears);
        }

        default long countWithBufferPost() {
            return count("bufferPost IS NOT NULL AND level != ?1", SponsorShip.PreviousYears);
        }

        default long countWithoutBufferPost() {
            return count("bufferPost IS NULL AND level != ?1", SponsorShip.PreviousYears);
        }
    }
}
