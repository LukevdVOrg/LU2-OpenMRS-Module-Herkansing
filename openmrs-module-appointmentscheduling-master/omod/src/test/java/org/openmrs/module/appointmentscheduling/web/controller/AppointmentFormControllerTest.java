package org.openmrs.module.appointmentscheduling.web.controller;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointmentscheduling.AppointmentType;
import org.openmrs.module.appointmentscheduling.PatientAppointment;
import org.openmrs.module.appointmentscheduling.PatientAppointment.AppointmentStatus;
import org.openmrs.module.appointmentscheduling.TimeSlot;
import org.openmrs.module.appointmentscheduling.api.AppointmentService;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AppointmentFormControllerTest extends BaseModuleWebContextSensitiveTest {

	private AppointmentFormController controller;

	private AppointmentService appointmentService;

	@Before
	public void setUp() throws Exception {
		executeDataSet("standardWebAppointmentTestDataset.xml");
		controller = new AppointmentFormController();
		appointmentService = Context.getService(AppointmentService.class);
	}

	@Test
	public void getAvailableTimes_shouldReturnNullWhenAppointmentTypeIsMissing() {
		PatientAppointment appointment = new PatientAppointment();

		List<TimeSlot> availableTimes = controller.getAvailableTimes(new ModelMap(), new MockHttpServletRequest(),
		        appointment, null, null, null, null, null, null);

		assertNull(availableTimes);
	}

	@Test
	public void getAvailableTimes_shouldReturnNullForInvalidDateInterval() {
		PatientAppointment appointment = appointmentWithType(1);
		Date date = new Date(1000L);

		List<TimeSlot> availableTimes = controller.getAvailableTimes(new ModelMap(), new MockHttpServletRequest(),
		        appointment, date, date, null, null, null, null);

		assertNull(availableTimes);
	}

	@Test
	public void getAvailableTimes_shouldClearPreviouslySelectedSlotWhenItIsNoLongerAvailable() {
		PatientAppointment appointment = appointmentWithType(1);
		TimeSlot voidedTimeSlot = appointmentService.getTimeSlot(3);
		appointment.setTimeSlot(voidedTimeSlot);

		List<TimeSlot> availableTimes = controller.getAvailableTimes(new ModelMap(), new MockHttpServletRequest(),
		        appointment, startOfTestData(), endOfTestData(), null, null, null, null);

		assertNotNull(availableTimes);
		assertFalse(availableTimes.isEmpty());
		assertFalse(containsTimeSlotId(availableTimes, voidedTimeSlot.getId()));
		assertNull(appointment.getTimeSlot());
	}

	@Test
	public void getAvailableTimes_shouldSeparateFullSlotsAndTheirRemainingTime() {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentWithType(1);
		ModelMap model = new ModelMap();

		List<TimeSlot> availableTimes = controller.getAvailableTimes(model, new MockHttpServletRequest(), appointment,
		        startOfTestData(), endOfTestData(), null, null, "true", null);

		TimeSlot fullTimeSlot = appointmentService.getTimeSlot(1);
		assertNotNull(availableTimes);
		assertTrue(model.get("fullSlots") instanceof List);
		assertTrue(model.get("overdueTimes") instanceof Map);
		assertTrue(containsTimeSlotId((List<?>) model.get("fullSlots"), fullTimeSlot.getId()));
		assertFalse(containsTimeSlotId(availableTimes, fullTimeSlot.getId()));
		assertEquals(Integer.valueOf(15), ((Map<?, ?>) model.get("overdueTimes")).get(fullTimeSlot.getId()));
	}

	@Test
	public void onSubmit_shouldRejectInvalidDateIntervalWhenSearchingForAvailableTime() throws Exception {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = new PatientAppointment();
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointment, "appointment");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("findAvailableTime", "true");
		Date date = new Date(1000L);

		String view = controller.onSubmit(request, appointment, result, date, date, null, null);

		assertNull(view);
		assertEquals("appointmentscheduling.Appointment.error.InvalidDateInterval",
		        result.getFieldError("timeSlot").getCode());
	}

	@Test
	public void onSubmit_shouldNotSaveAppointmentWhenRequiredFieldsAreMissing() throws Exception {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = new PatientAppointment();
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointment, "appointment");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("save", "Save");

		String view = controller.onSubmit(request, appointment, result, null, null, null, null);

		assertNull(view);
		assertTrue(result.hasErrors());
		assertNull(appointment.getId());
	}

	@Test
	public void onSubmit_shouldSaveValidAppointmentAsScheduledAndRedirect() throws Exception {
		Context.authenticate("admin", "test");
		PatientAppointment appointment = appointmentWithType(1);
		appointment.setPatient(Context.getPatientService().getPatient(1));
		appointment.setTimeSlot(appointmentService.getTimeSlot(4));
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointment, "appointment");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("save", "Save");

		String view = controller.onSubmit(request, appointment, result, null, null, null, null);

		assertEquals("redirect:appointmentList.list", view);
		assertNotNull(appointment.getId());
		assertEquals(AppointmentStatus.SCHEDULED, appointment.getStatus());
	}

	private Date startOfTestData() {
		return new Date(0L);
	}

	private Date endOfTestData() {
		return new Date(2000000000000L);
	}

	private boolean containsTimeSlotId(List<?> timeSlots, Integer timeSlotId) {
		for (Object item : timeSlots) {
			if (timeSlotId.equals(((TimeSlot) item).getId())) {
				return true;
			}
		}
		return false;
	}

	private PatientAppointment appointmentWithType(Integer appointmentTypeId) {
		AppointmentType appointmentType = appointmentService.getAppointmentType(appointmentTypeId);
		PatientAppointment appointment = new PatientAppointment();
		appointment.setAppointmentType(appointmentType);
		return appointment;
	}
}
