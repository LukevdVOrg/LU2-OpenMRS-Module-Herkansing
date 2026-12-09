package org.openmrs.module.appointmentscheduling.web.controller;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.GlobalProperty;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointmentscheduling.PatientAppointment;
import org.openmrs.module.appointmentscheduling.PatientAppointment.AppointmentStatus;
import org.openmrs.module.appointmentscheduling.AppointmentUtils;
import org.openmrs.module.appointmentscheduling.api.AppointmentService;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BeanPropertyBindingResult;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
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

	@Test
	public void onSubmit_shouldCheckInAppointmentAndCreateVisit() {
		Context.authenticate("admin", "test");
		saveGlobalProperty(AppointmentUtils.GP_DEFAULT_VISIT_TYPE, "1");
		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("checkIn", "true");
		ModelMap model = modelWithWaitingTimes(appointment);

		controller.onSubmit(request, Collections.<PatientAppointment>emptyList(),
		        new BeanPropertyBindingResult(appointment, "appointment"), appointment, model, null, null);

		PatientAppointment checkedIn = appointmentService.getPatientAppointment(1);
		assertEquals(AppointmentStatus.WAITING, checkedIn.getStatus());
		assertNotNull(checkedIn.getVisit());
		assertEquals(Integer.valueOf(1), checkedIn.getVisit().getVisitType().getId());
		assertTrue(((Map<?, ?>) model.get("waitingTimes")).get(1).toString().startsWith("0 "));
		assertEquals(Integer.valueOf(1), ((Map<?, ?>) model.get("sortableWaitingTimes")).get(1));
	}

	@Test
	public void onSubmit_shouldEndActiveVisitWhenCompletingAppointment() {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("endConsultation", "true");

		controller.onSubmit(request, Collections.<PatientAppointment>emptyList(),
		        new BeanPropertyBindingResult(appointment, "appointment"), appointment, new ModelMap(), null, null);

		PatientAppointment completed = appointmentService.getPatientAppointment(1);
		assertEquals(AppointmentStatus.COMPLETED, completed.getStatus());
		assertNull(completed.getVisit());
	}

	@Test
	public void onSubmit_shouldMarkAppointmentMissedAndClearWaitingTime() {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("missAppointment", "true");
		ModelMap model = modelWithWaitingTimes(appointment);

		controller.onSubmit(request, Collections.<PatientAppointment>emptyList(),
		        new BeanPropertyBindingResult(appointment, "appointment"), appointment, model, null, null);

		assertEquals(AppointmentStatus.MISSED, appointmentService.getPatientAppointment(1).getStatus());
		assertEquals("", ((Map<?, ?>) model.get("waitingTimes")).get(1));
		assertEquals(Integer.valueOf(0), ((Map<?, ?>) model.get("sortableWaitingTimes")).get(1));
	}

	@Test
	public void onSubmit_shouldCancelAppointmentAndClearWaitingTime() {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("cancelAppointment", "true");
		ModelMap model = modelWithWaitingTimes(appointment);

		controller.onSubmit(request, Collections.<PatientAppointment>emptyList(),
		        new BeanPropertyBindingResult(appointment, "appointment"), appointment, model, null, null);

		assertEquals(AppointmentStatus.CANCELLED, appointmentService.getPatientAppointment(1).getStatus());
		assertEquals("", ((Map<?, ?>) model.get("waitingTimes")).get(1));
		assertEquals(Integer.valueOf(0), ((Map<?, ?>) model.get("sortableWaitingTimes")).get(1));
	}

	@Test
	public void getAppointmentList_shouldHideCancelledAppointmentsUnlessRequested() {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		appointmentService.changeAppointmentStatus(appointment, AppointmentStatus.CANCELLED);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setMethod("POST");
		ModelMap model = new ModelMap();

		List<PatientAppointment> hidden = controller.getAppointmentList(request, request.getSession(), model, null,
		        startOfTestData(), endOfTestData(), null, null, null, null);
		List<PatientAppointment> included = controller.getAppointmentList(request, request.getSession(), model, "true",
		        startOfTestData(), endOfTestData(), null, null, null, null);

		assertFalse(containsAppointmentId(hidden, 1));
		assertTrue(containsAppointmentId(included, 1));
	}

	@Test
	public void getWaitingTimes_shouldCalculateWaitingTimeForWaitingAppointment() {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		appointmentService.changeAppointmentStatus(appointment, AppointmentStatus.WAITING);
		ModelMap model = new ModelMap();

		controller.getWaitingTimes(model, Collections.singletonList(appointment));

		Map<?, ?> waitingTimes = (Map<?, ?>) model.get("waitingTimes");
		Map<?, ?> sortableWaitingTimes = (Map<?, ?>) model.get("sortableWaitingTimes");
		assertNotNull(waitingTimes.get(appointment.getId()));
		assertTrue(((Integer) sortableWaitingTimes.get(appointment.getId())) >= 0);
	}

	@Test
	public void modelAttributes_shouldProvideStatusesProvidersAndAppointmentTypes() {
		Context.authenticate("admin", "test");

		assertEquals(AppointmentStatus.values().length, controller.getAppointmentStatusList().size());
		assertFalse(controller.getProviderList().isEmpty());
		assertFalse(controller.getAppointmentTypeList().isEmpty());
	}

	@Test
	public void getAppointmentList_shouldReturnEmptyListWhenUserIsNotAuthenticated() {
		Context.logout();
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setMethod("POST");

		List<PatientAppointment> appointments = controller.getAppointmentList(request, request.getSession(),
		        new ModelMap(), null, startOfTestData(), endOfTestData(), null, null, null, null);

		assertTrue(appointments.isEmpty());
	}

	@Test
	public void getAppointmentList_shouldApplyTodayAsDefaultDateRangeOnGet() {
		Context.authenticate("admin", "test");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setMethod("GET");
		ModelMap model = new ModelMap();

		List<PatientAppointment> appointments = controller.getAppointmentList(request, request.getSession(), model, null,
		        null, null, null, null, null, null);

		assertNotNull(appointments);
		assertNotNull(model.get("waitingTimes"));
		assertNotNull(model.get("sortableWaitingTimes"));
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

	private ModelMap modelWithWaitingTimes(PatientAppointment appointment) {
		Map<Integer, String> waitingTimes = new HashMap<Integer, String>();
		waitingTimes.put(appointment.getId(), "5 minutes");
		Map<Integer, Integer> sortableWaitingTimes = new HashMap<Integer, Integer>();
		sortableWaitingTimes.put(appointment.getId(), 5);
		ModelMap model = new ModelMap();
		model.put("waitingTimes", waitingTimes);
		model.put("sortableWaitingTimes", sortableWaitingTimes);
		return model;
	}

	private void saveGlobalProperty(String propertyName, String value) {
		GlobalProperty property = new GlobalProperty();
		property.setProperty(propertyName);
		property.setPropertyValue(value);
		Context.getAdministrationService().saveGlobalProperty(property);
	}
}
