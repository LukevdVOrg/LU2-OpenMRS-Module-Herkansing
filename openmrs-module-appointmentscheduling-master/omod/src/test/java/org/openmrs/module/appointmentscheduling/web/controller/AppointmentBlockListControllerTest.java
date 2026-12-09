package org.openmrs.module.appointmentscheduling.web.controller;

import java.util.Date;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.Location;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointmentscheduling.AppointmentBlock;
import org.openmrs.module.appointmentscheduling.PatientAppointment;
import org.openmrs.module.appointmentscheduling.PatientAppointment.AppointmentStatus;
import org.openmrs.module.appointmentscheduling.api.AppointmentService;
import org.openmrs.web.WebConstants;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ModelMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AppointmentBlockListControllerTest extends BaseModuleWebContextSensitiveTest {

	private AppointmentBlockListController controller;

	private AppointmentService appointmentService;

	@Before
	public void setUp() throws Exception {
		executeDataSet("standardWebAppointmentTestDataset.xml");
		Context.authenticate("admin", "test");
		controller = new AppointmentBlockListController();
		appointmentService = Context.getService(AppointmentService.class);
	}

	@Test
	public void showForm_shouldSetDefaultDateRangeInSessionAndModel() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		ModelMap model = new ModelMap();

		controller.showForm(request, model);

		assertNotNull(request.getSession().getAttribute("fromDate"));
		assertNotNull(request.getSession().getAttribute("toDate"));
		assertEquals(request.getSession().getAttribute("fromDate"), model.get("fromDate"));
		assertEquals(request.getSession().getAttribute("toDate"), model.get("toDate"));
	}

	@Test
	public void showForm_shouldRestoreSelectedFiltersFromSession() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		Location location = Context.getLocationService().getLocation(3);
		String fromDate = Context.getDateTimeFormat().format(new Date(1000L));
		String toDate = Context.getDateTimeFormat().format(new Date(2000L));
		request.getSession().setAttribute("chosenLocation", location);
		request.getSession().setAttribute("chosenProvider", Integer.valueOf(1));
		request.getSession().setAttribute("chosenType", Integer.valueOf(1));
		request.getSession().setAttribute("fromDate", fromDate);
		request.getSession().setAttribute("toDate", toDate);
		request.getSession().setAttribute("lastLocale", Context.getLocale());
		ModelMap model = new ModelMap();

		controller.showForm(request, model);

		assertEquals(location, model.get("chosenLocation"));
		assertEquals(Integer.valueOf(1), model.get("chosenProvider"));
		assertEquals(Integer.valueOf(1), model.get("chosenType"));
		assertEquals(fromDate, model.get("fromDate"));
		assertEquals(toDate, model.get("toDate"));
	}

	@Test
	public void getLocation_shouldReturnProvidedLocation() {
		Location location = Context.getLocationService().getLocation(3);

		assertEquals(location, controller.getLocation(location));
	}

	@Test
	public void onSubmit_shouldRedirectToAddFormAndRememberFilters() throws Exception {
		MockHttpServletRequest request = requestWithDateRange();
		request.addParameter("add", "Add");
		Location location = Context.getLocationService().getLocation(3);

		String view = controller.onSubmit(request, new ModelMap(), startDate(), endDate(), location, 1, 1, null, null);

		assertEquals("redirect:appointmentBlockForm.form?redirectedFrom=appointmentBlockList.list", view);
		assertEquals(location, request.getSession().getAttribute("chosenLocation"));
		assertEquals(Integer.valueOf(1), request.getSession().getAttribute("chosenType"));
		assertEquals(Integer.valueOf(1), request.getSession().getAttribute("chosenProvider"));
	}

	@Test
	public void onSubmit_shouldRedirectToEditFormWhenBlockIsSelected() throws Exception {
		MockHttpServletRequest request = requestWithDateRange();
		request.addParameter("edit", "Edit");

		String view = controller.onSubmit(request, new ModelMap(), startDate(), endDate(), null, null, null, 1, null);

		assertEquals("redirect:appointmentBlockForm.form?appointmentBlockId=1&redirectedFrom=appointmentBlockList.list",
		        view);
	}

	@Test
	public void onSubmit_shouldReportWhenEditIsRequestedWithoutSelectedBlock() throws Exception {
		MockHttpServletRequest request = requestWithDateRange();
		request.addParameter("edit", "Edit");

		String view = controller.onSubmit(request, new ModelMap(), startDate(), endDate(), null, null, null, null, null);

		assertNull(view);
		assertEquals("appointmentscheduling.AppointmentBlock.error.selectAppointmentBlock",
		        request.getSession().getAttribute(WebConstants.OPENMRS_MSG_ATTR));
	}

	@Test
	public void onSubmit_shouldSwitchToCalendarView() throws Exception {
		MockHttpServletRequest request = requestWithDateRange();

		String view = controller.onSubmit(request, new ModelMap(), startDate(), endDate(), null, null, null, null,
		        "changeToCalendarView");

		assertEquals("redirect:appointmentBlockCalendar.list", view);
	}

	@Test
	public void onSubmit_shouldSetDateIntervalErrorWhenAddingWithInvalidDates() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("add", "Add");
		Date date = startDate();

		String view = controller.onSubmit(request, new ModelMap(), date, date, null, null, null, null, null);

		assertEquals("redirect:appointmentBlockForm.form?redirectedFrom=appointmentBlockList.list", view);
		assertEquals("appointmentscheduling.AppointmentBlock.error.InvalidDateInterval",
		        request.getSession().getAttribute(WebConstants.OPENMRS_ERROR_ATTR));
	}

	@Test
	public void onSubmit_shouldCancelScheduledAppointmentsWhenVoidingBlock() throws Exception {
		MockHttpServletRequest request = requestWithDateRange();

		String view = controller.onSubmit(request, new ModelMap(), startDate(), endDate(), null, null, null, 1, "void");

		PatientAppointment appointment = appointmentService.getPatientAppointment(1);
		assertEquals("redirect:appointmentBlockList.list", view);
		assertEquals(AppointmentStatus.CANCELLED, appointment.getStatus());
		assertTrue(appointmentService.getAppointmentBlock(1).isVoided());
		assertEquals("appointmentscheduling.AppointmentBlock.voidedSuccessfully",
		        request.getSession().getAttribute(WebConstants.OPENMRS_MSG_ATTR));
	}

	@Test
	public void onSubmit_shouldPurgeBlockWithoutAppointments() throws Exception {
		MockHttpServletRequest request = requestWithDateRange();

		String view = controller.onSubmit(request, new ModelMap(), startDate(), endDate(), null, null, null, 2, "purge");

		assertEquals("redirect:appointmentBlockList.list", view);
		assertEquals("appointmentscheduling.AppointmentBlock.purgedSuccessfully",
		        request.getSession().getAttribute(WebConstants.OPENMRS_MSG_ATTR));
	}

	private MockHttpServletRequest requestWithDateRange() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		return request;
	}

	private Date startDate() {
		return new Date(1000L);
	}

	private Date endDate() {
		return new Date(2000L);
	}
}
