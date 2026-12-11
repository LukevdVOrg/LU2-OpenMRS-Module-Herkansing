package org.openmrs.module.appointmentscheduling.rest.resource.openmrs1_9;

import org.openmrs.module.appointmentscheduling.PatientAppointment;
import org.openmrs.module.appointmentscheduling.AppointmentUtils;
import org.openmrs.module.appointmentscheduling.rest.controller.AppointmentRestController;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.context.Context;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.openmrs.module.webservices.rest.web.annotation.Resource;

@Resource(name = RestConstants.VERSION_1 + AppointmentRestController.APPOINTMENT_SCHEDULING_REST_NAMESPACE + "/appointmentallowingoverbook", supportedClass = PatientAppointment.class,
            supportedOpenmrsVersions = {"1.9.* - 9.*"})
public class AppointmentAllowingOverbookResource1_9 extends AppointmentResource1_9 {

	private final Log log = LogFactory.getLog(this.getClass());

	@Override
	public PatientAppointment save(PatientAppointment appointment) {
		Context.requirePrivilege(AppointmentUtils.PRIV_SQUEEZE_APPOINTMENTS);
		log.warn("AUDIT Appointment overbooking authorized for user "
				+ Context.getAuthenticatedUser().getUsername());
		return save(appointment, true);
	}

}
