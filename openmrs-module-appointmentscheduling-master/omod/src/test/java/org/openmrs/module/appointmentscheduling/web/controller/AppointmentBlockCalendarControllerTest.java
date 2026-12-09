package org.openmrs.module.appointmentscheduling.web.controller;

import java.util.Date;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.Location;
import org.openmrs.api.context.Context;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ModelMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AppointmentBlockCalendarControllerTest extends BaseModuleWebContextSensitiveTest {

	private AppointmentBlockCalendarController controller;

	@Before
	public void setUp() throws Exception {
		executeDataSet("standardWebAppointmentTestDataset.xml");
		Context.authenticate("admin", "test");
		controller = new AppointmentBlockCalendarController();
	}

	@Test
	public void showForm_shouldCreateDefaultDateRange() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		ModelMap model = new ModelMap();

		controller.showForm(request, model);

		assertTrue(((Long) model.get("toDate")) > ((Long) model.get("fromDate")));
		assertNotNull(request.getSession().getAttribute("fromDate"));
		assertNotNull(request.getSession().getAttribute("toDate"));
	}

	@Test
	public void showForm_shouldRestoreDateRangeAndFiltersFromSession() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		Date start = new Date(1000L);
		Date end = new Date(200000L);
		Location location = Context.getLocationService().getLocation(3);
		request.getSession().setAttribute("chosenLocation", location);
		request.getSession().setAttribute("chosenProvider", Integer.valueOf(1));
		request.getSession().setAttribute("chosenType", Integer.valueOf(1));
		request.getSession().setAttribute("fromDate", Context.getDateTimeFormat().format(start));
		request.getSession().setAttribute("toDate", Context.getDateTimeFormat().format(end));
		request.getSession().setAttribute("lastLocale", Context.getLocale());
		ModelMap model = new ModelMap();
		Date formattedStart = Context.getDateTimeFormat().parse(Context.getDateTimeFormat().format(start));
		Date formattedEnd = Context.getDateTimeFormat().parse(Context.getDateTimeFormat().format(end));

		controller.showForm(request, model);

		assertEquals(location, model.get("chosenLocation"));
		assertEquals(Integer.valueOf(1), model.get("chosenProvider"));
		assertEquals(Integer.valueOf(1), model.get("chosenType"));
		assertEquals(Long.valueOf(formattedStart.getTime()), model.get("fromDate"));
		assertEquals(Long.valueOf(formattedEnd.getTime()), model.get("toDate"));
	}

	@Test
	public void getAppointmentTypeList_shouldReturnActiveAppointmentTypes() {
		assertFalse(controller.getAppointmentTypeList().isEmpty());
	}

	@Test
	public void getProviderList_shouldReturnProviders() {
		assertFalse(controller.getProviderList().isEmpty());
	}

	@Test
	public void loadForm_shouldRedirectToNewBlockForSingleDayClick() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		long day = new Date(1000L).getTime();

		String view = controller.loadForm(request, new ModelMap(), "addNewAppointmentBlock",
		        Context.getLocationService().getLocation(3), 1, 1, day, day, null);

		assertTrue(view.startsWith("redirect:appointmentBlockForm.form?fromDate="));
		assertTrue(view.endsWith("&redirectedFrom=appointmentBlockCalendar.list"));
		assertFalse(view.contains("&toDate="));
		assertEquals(Integer.valueOf(1), request.getSession().getAttribute("chosenType"));
	}

	@Test
	public void loadForm_shouldIncludeBothDatesForRangeClick() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		long start = new Date(1000L).getTime();
		long end = new Date(200000L).getTime();

		String view = controller.loadForm(request, new ModelMap(), "addNewAppointmentBlock", null, 1, 1, start, end,
		        null);

		assertTrue(view.contains("&toDate="));
		assertTrue(view.endsWith("&redirectedFrom=appointmentBlockCalendar.list"));
	}

	@Test
	public void loadForm_shouldRedirectToTableView() {
		String view = controller.loadForm(new MockHttpServletRequest(), new ModelMap(), "changeToTableView", null, null,
		        null, Long.valueOf(1000L), Long.valueOf(2000L), null);

		assertEquals("redirect:appointmentBlockList.list", view);
	}

	@Test
	public void loadForm_shouldRedirectToSelectedBlockForEditing() {
		String view = controller.loadForm(new MockHttpServletRequest(), new ModelMap(), "editAppointmentBlock", null,
		        null, null, Long.valueOf(1000L), Long.valueOf(2000L), 4);

		assertEquals("redirect:appointmentBlockForm.form?appointmentBlockId=4&redirectedFrom=appointmentBlockCalendar.list",
		        view);
	}

	@Test
	public void loadForm_shouldRememberFiltersInSession() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		Location location = Context.getLocationService().getLocation(3);

		controller.loadForm(request, new ModelMap(), "changeToTableView", location, 1, 1, Long.valueOf(1000L),
		        Long.valueOf(2000L), null);

		assertEquals(location, request.getSession().getAttribute("chosenLocation"));
		assertEquals(Integer.valueOf(1), request.getSession().getAttribute("chosenType"));
		assertEquals(Integer.valueOf(1), request.getSession().getAttribute("chosenProvider"));
	}
}
