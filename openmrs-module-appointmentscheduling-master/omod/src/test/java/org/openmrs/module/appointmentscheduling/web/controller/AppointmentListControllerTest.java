package org.openmrs.module.appointmentscheduling.web.controller;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointmentscheduling.PatientAppointment;
import org.openmrs.module.appointmentscheduling.PatientAppointment.AppointmentStatus;
import org.openmrs.module.appointmentscheduling.api.AppointmentService;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BeanPropertyBindingResult;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AppointmentListControllerTest extends BaseModuleWebContextSensitiveTest {

	private AppointmentListController controller;

	private AppointmentService appointmentService;

	@Before
	public void setUp() throws Exception {
		executeDataSet("standardWebAppointmentTestDataset.xml");
		controller = new AppointmentListController();
		appointmentService = Context.getService(AppointmentService.class);
	}

	@Test
	public void getAppointmentList_shouldReturnAppointmentsAndPopulateWaitingTimeModels() {
		Context.authenticate("admin", "test");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setMethod("POST");
		ModelMap model = new ModelMap();

		List<PatientAppointment> appointments = controller.getAppointmentList(request, request.getSession(), model,
		        null, startOfTestData(), endOfTestData(), null, null, null, null);

		assertFalse(appointments.isEmpty());
		assertTrue(containsAppointmentId(appointments, 1));
		Map<?, ?> waitingTimes = (Map<?, ?>) model.get("waitingTimes");
		Map<?, ?> sortableWaitingTimes = (Map<?, ?>) model.get("sortableWaitingTimes");
		assertEquals("", waitingTimes.get(1));
		assertEquals(Integer.valueOf(0), sortableWaitingTimes.get(1));
	}

	@Test
	public void onSubmit_shouldMoveScheduledAppointmentToConsultationAndRedirectToPatientDashboard() {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("startConsultation", "true");
		ModelMap model = new ModelMap();
		Map<Integer, String> waitingTimes = new HashMap<Integer, String>();
		waitingTimes.put(appointment.getId(), "5 minutes");
		Map<Integer, Integer> sortableWaitingTimes = new HashMap<Integer, Integer>();
		sortableWaitingTimes.put(appointment.getId(), 5);
		model.put("waitingTimes", waitingTimes);
		model.put("sortableWaitingTimes", sortableWaitingTimes);

		String view = controller.onSubmit(request, Collections.<PatientAppointment>emptyList(),
		        new BeanPropertyBindingResult(appointment, "appointment"), appointment, model, null, null);

		assertEquals(AppointmentStatus.INCONSULTATION, appointment.getStatus());
		assertEquals("", waitingTimes.get(appointment.getId()));
		assertEquals(Integer.valueOf(0), sortableWaitingTimes.get(appointment.getId()));
		assertEquals("redirect:/patientDashboard.form?patientId=1", view);
	}

	private Date startOfTestData() {
		return new Date(0L);
	}

	private Date endOfTestData() {
		return new Date(2000000000000L);
	}

	private boolean containsAppointmentId(List<PatientAppointment> appointments, Integer appointmentId) {
		for (PatientAppointment appointment : appointments) {
			if (appointmentId.equals(appointment.getId())) {
				return true;
			}
		}
		return false;
	}
}
