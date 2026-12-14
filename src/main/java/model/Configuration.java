package model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.data.repository.Find;
import jakarta.data.repository.First;
import java.util.Optional;

@Entity
public class Configuration extends ManagedEntity implements Comparable<Configuration> {

	@Enumerated(EnumType.STRING)
	public ConfigurationKey key;

	public String value;

	@Override
	public String toString() {
		return this.key + " : " + this.value;
	}

	@Override
	public int compareTo(Configuration o) {
		return key.compareTo(o.key);
	}

    public interface Repo extends ManagedRepository<Configuration> {

        @Find @First
        Optional<Configuration> findByKey(ConfigurationKey key);


        /**
         * Retourne l'API KEY sauvée en BD. En local, si la clé n'est pas définie alors
         * la google map fonctionne quand même. MAIS en Prod/Staging, il FAUT une API
         * Key sinon la carte ne fonctionne pas c'est certainement une restriction
         * google.
         * 
         * L'API KEY de Prod ne peut pas être utilisée en local, car nous l'avons
         * restreinte pour ne fonctionner qu'avec les domaines *.rivieradev.fr et
         * *.rivieradev.com afin de suivre les recommandations de sécurité décrites par
         * Google.
         * 
         * Pour générer une nouvelle API KEY :
         * https://developers.google.com/maps/documentation/javascript/get-api-key?hl=Fr
         */
        default String getGoogleMapApiKey() {
            Configuration config = findByKey(ConfigurationKey.GOOGLE_MAP_API_KEY).orElse(null);
            if (config != null) {
                return config.value;
            }
            return null;
        }

        /**
         * Retourne la date de début de la conférence telle qu'elle est stockée en BD.
         * Elle devrait être au format ISO. Ex: 2019-05-15T08:20:00
         * 
         * @return la date de début de la conférence
         */
        default String getEventStartDate() {
            Configuration config = findByKey(ConfigurationKey.EVENT_START_DATE).orElse(null);
            if (config != null) {
                return config.value;
            }
            return null;
        }

        /**
         * Retourne la date de fin de la conférence telle qu'elle est stockée en BD.
         * Elle devrait être au format ISO. Ex: 2019-05-15T08:20:00
         * 
         * @return la date de fin de la conférence
         */
        default String getEventEndDate() {
            Configuration config = findByKey(ConfigurationKey.EVENT_END_DATE).orElse(null);
            if (config != null) {
                return config.value;
            }
            return null;
        }

        /**
         * Retourne true si le programme complet doit être affiché, faux sinon.
         */
        default boolean displayFullSchedule() {
            Configuration config = findByKey(ConfigurationKey.DISPLAY_FULL_SCHEDULE).orElse(null);
            return config != null && config.value.equals("true");
        }

        /**
         * Retourne true si les speakers de la nouvelle édition doivent être affichés
         * (utile avant que le programme définitif ne soit connu)
         */
        default boolean displayNewSpeakers() {
            Configuration config = findByKey(ConfigurationKey.DISPLAY_NEW_SPEAKERS).orElse(null);
            return config != null && config.value.equals("true");
        }

        /**
         * Retourne la page à mettre en avant sur la home page et dans le menu. 'CFP' :
         * La page du CFP 'TICKETS' : La page d'achat de tickets 'SPONSORS' : La page
         * pour devenir un sponsor
         */
        default String getPromotedPage() {
            Configuration config = findByKey(ConfigurationKey.PROMOTED_PAGE).orElse(null);
            return config != null ? config.value : null;
        }

        /**
         * Retourne la 2ème page à mettre en avant sur la home page. 'SPONSORS' : La
         * page pour devenir un sponsor 'SCHEDULE' : Le programme
         */
        default String getPromotedPage2() {
            Configuration config = findByKey(ConfigurationKey.PROMOTED_PAGE_2).orElse(null);
            return config != null ? config.value : null;
        }

        /**
         * Retourne l'Url de la page où on peut acheter les billets.
         */
        default String getTicketingUrl() {
            Configuration config = findByKey(ConfigurationKey.TICKETING_URL).orElse(null);
            return config != null ? config.value : null;
        }

        /**
         * Retourne true s'il est possible d'acheter des billets. (utile pour enlever
         * l'accès à la page de vente des billets)
         */
        default boolean ticketingIsOpen() {
            Configuration config = findByKey(ConfigurationKey.TICKETING_OPEN).orElse(null);
            return config != null && config.value.equals("true");
        }

        /**
         * Retourne l'Url de la page de l'organisme de formation.
         */
        default String getTicketingTrainingUrl() {
            Configuration config = findByKey(ConfigurationKey.TICKETING_TRAINING_URL).orElse(null);
            return config != null ? config.value : null;
        }

        /**
         * Retourne true s'il est possible d'accéder à la page de l'organisme de formation 
         * (utile en attendant que la page soit prête)
         */
        default boolean ticketingTrainingIsOpen() {
            Configuration config = findByKey(ConfigurationKey.TICKETING_TRAINING_OPEN).orElse(null);
            return config != null && config.value.equals("true");
        }

        /**
         * Retourne l'Url de la page de Openfeedback du talk.
         */
        default String getFeedbackUrl(Long id) {
            Configuration config = findByKey(ConfigurationKey.FEEDBACK_URL).orElse(null);
            return config != null ? config.value + "/" + id : null;
        }

        /**
         * Return true if Call For Paper is opened, false otherwise
         */
        default boolean cfpIsOpened() {
            Configuration config = findByKey(ConfigurationKey.CFP_OPEN).orElse(null);
            return config != null && config.value.equals("true");
        }

        /**
         * Return the Call for Paper URL
         */
        default String getCfpUrl() {
            Configuration config = findByKey(ConfigurationKey.CFP_URL).orElse(null);
            return config != null ? config.value : null;
        }

        /**
         * Retourne true si le menu doit permettre d'afficher la page des talks (utile
         * pour enlever l'accès à la page tant qu'on n'a pas encore de talks)
         */
        default boolean displayTalks() {
            Configuration config = findByKey(ConfigurationKey.DISPLAY_TALKS).orElse(null);
            return config != null && config.value.equals("true");
        }

        default String getSponsoringLeafletUrl() {
            Configuration config = findByKey(ConfigurationKey.SPONSORING_LEAFLET_URL).orElse(null);
            return config != null ? config.value : null;
        }

        /**
         * Covid19 newsletter URL
         */
        default String getCancelledUrl() {
            Configuration config = findByKey(ConfigurationKey.CANCELLED_URL).orElse(null);
            return config != null ? config.value : null;
        }
    }
}
