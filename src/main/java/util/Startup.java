package util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalUnit;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import model.*;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.quarkiverse.renarde.transporter.DatabaseTransporter;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.logging.Log;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class Startup {

	@ConfigProperty(name = "dev-auto-setup.url") 
	Optional<String> devAutoSetupUrl;

	/**
     * This method is executed at the start of your application
     */
	@Transactional
    public void start(@Observes StartupEvent evt) {
        // in DEV mode we seed some data
        if(LaunchMode.current() == LaunchMode.DEVELOPMENT) {
        	if(User_.repo().findByUsername("user").isEmpty()) {
        		Log.infof("Adding test admin username: 'user', password: 'user'");
        		User user = new User();
        		user.firstName = "Testing";
        		user.lastName = "Tester";
        		user.userName = "user";
        		user.password = BcryptUtil.bcryptHash("user");
        		user.isBCrypt = true;
        		user.persist();
        	} else {
        		Log.infof("Test user already exists: not adding");
        	}
        	if(devAutoSetupUrl.isPresent()) {
        		if(Organiser_.repo().count() == 0) {
        			String dataSource = devAutoSetupUrl.get();
        			Log.infof("Loading data from %s", dataSource);
        			try {
        				try(InputStream is = new URL(dataSource).openStream()){
        					String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        					// FIXME: this is not nice
        					Configuration_.repo().deleteAll();
        					Organiser_.repo().deleteAll();
        					PreviousSpeaker_.repo().deleteAll();
        					PricePack_.repo().deleteAll();
        					PricePackDate_.repo().deleteAll();
        					Speaker_.repo().deleteAll(); 
        					Sponsor_.repo().deleteAll();
        					Talk_.repo().deleteAll();
        					Slot_.repo().deleteAll();
        					TalkTheme_.repo().deleteAll();
        					TalkType_.repo().deleteAll();
        					TemporarySlot_.repo().deleteAll();
        					Track_.repo().deleteAll();
        					Map<Class<?>,List<?>> entities = DatabaseTransporter.importEntities(json);
        					// Load the entities in the proper order: relation targets before relation owners
        					for (Class<?> entityType : DatabaseTransporter.sortedEntityTypes()) {
        						List<?> list = entities.get(entityType);
        						if(list != null) {
        							for (Object o : list) {
        								ManagedEntity entity = (ManagedEntity) o;
        								if(entity instanceof Speaker sp) {
        									// for testing stuff
        									sp.email = "email@example.com";
        								}
        								// FIXME: this is not nice
        								// remove the ID, to get a fresh entity
        								((ManagedEntity)entity).id = null;
        								entity.persist();
        							}
        						}
        					}
        				}
        			} catch (IOException e) {
        				throw new UncheckedIOException(e);
        			}
        		} else {
            		Log.infof("There is already some data (>0 organisers) so not loading prod data");
        		}
        	}
        }
    }
}
