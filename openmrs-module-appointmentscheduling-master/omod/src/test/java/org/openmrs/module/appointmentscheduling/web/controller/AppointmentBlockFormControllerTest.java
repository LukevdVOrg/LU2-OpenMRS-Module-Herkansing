package org.openmrs.module.appointmentscheduling.web.controller;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.Location;
import org.openmrs.Provider;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointmentscheduling.AppointmentBlock;
import org.openmrs.module.appointmentscheduling.AppointmentType;
import org.openmrs.module.appointmentscheduling.TimeSlot;
import org.openmrs.module.appointmentscheduling.api.AppointmentService;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BeanPropertyBindingResult;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AppointmentBlockFormControllerTest extends BaseModuleWebContextSensitiveTest {

	private AppointmentBlockFormController controller;

	private AppointmentService appointmentService;

	@Before
	public void setUp() throws Exception {
		executeDataSet("standardWebAppointmentTestDataset.xml");
		Context.authenticate("admin", "test");
		controller = new AppointmentBlockFormController();
		appointmentService = Context.getService(AppointmentService.class);
	}

	@Test
	public void getAppointmentBlock_shouldReturnExistingBlockWhenIdIsProvided() {
		AppointmentBlock block = controller.getAppointmentBlock(1);

		assertEquals(Integer.valueOf(1), block.getId());
	}

	@Test
	public void getAppointmentBlock_shouldReturnNewBlockWhenIdIsMissing() {
		AppointmentBlock block = controller.getAppointmentBlock(null);

		assertNotNull(block);
		assertNull(block.getId());
	}

	@Test
	public void getTimeSlotLength_shouldUseProvidedValue() {
		AppointmentBlock block = new AppointmentBlock();

		assertEquals("20", controller.getTimeSlotLength(block, "20"));
	}

	@Test
	public void getTimeSlotLength_shouldUseExistingBlockSlotLength() {
		AppointmentBlock block = appointmentService.getAppointmentBlock(1);

		assertEquals("60", controller.getTimeSlotLength(block, null));
	}

	@Test
	public void showForm_shouldAddExistingBlockAndSlotLengthToModel() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setParameter("appointmentBlockId", "1");
		ModelMap model = new ModelMap();

		controller.showForm(model, request);

		assertEquals(Integer.valueOf(1), ((AppointmentBlock) model.get("appointmentBlock")).getId());
		assertEquals("60", model.get("timeSlotLength"));
	}

	@Test
	public void showForm_shouldCreateBlockWithDatesWhenOpenedFromCalendar() throws Exception {
		Date start = futureStart();
		Date end = new Date(start.getTime() + 60 * 60 * 1000L);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setParameter("redirectedFrom", "appointmentBlockCalendar.list");
		request.setParameter("fromDate", Context.getDateTimeFormat().format(start));
		request.setParameter("toDate", Context.getDateTimeFormat().format(end));
		ModelMap model = new ModelMap();

		controller.showForm(model, request);

		AppointmentBlock block = (AppointmentBlock) model.get("appointmentBlock");
		assertEquals(start, block.getStartDate());
		assertEquals(end, block.getEndDate());
		assertEquals("appointmentBlockCalendar.list", model.get("redirectedFrom"));
	}

	@Test
	public void onSubmit_shouldRejectStartDateInThePast() throws Exception {
		Date start = new Date(946684800000L);
		AppointmentBlock block = validBlock(new Date(start.getTime() + 60 * 60 * 1000L));
		block.setStartDate(start);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(block, "appointmentBlock");
		MockHttpServletRequest request = saveRequest();

		String view = controller.onSubmit(request, new ModelMap(), block, result, "30", "no",
		        "appointmentBlockList.list", null);

		assertNull(view);
		assertEquals("appointmentscheduling.AppointmentBlock.error.dateCannotBeInThePast",
		        result.getFieldError("startDate").getCode());
	}

	@Test
	public void onSubmit_shouldRejectEndDateThatDoesNotFollowStartDate() throws Exception {
		Date start = futureStart();
		AppointmentBlock block = validBlock(start);
		block.setStartDate(start);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(block, "appointmentBlock");
		MockHttpServletRequest request = saveRequest();

		String view = controller.onSubmit(request, new ModelMap(), block, result, "30", "no",
		        "appointmentBlockList.list", null);

		assertNull(view);
		assertEquals("appointmentscheduling.AppointmentBlock.error.InvalidDateInterval",
		        result.getFieldError("endDate").getCode());
	}

	@Test
	public void onSubmit_shouldRejectNonPositiveSlotLength() throws Exception {
		Date start = futureStart();
		AppointmentBlock block = validBlock(new Date(start.getTime() + 60 * 60 * 1000L));
		block.setStartDate(start);
		MockHttpServletRequest request = saveRequest();

		String view = controller.onSubmit(request, new ModelMap(), block,
		        new BeanPropertyBindingResult(block, "appointmentBlock"), "0", "no",
		        "appointmentBlockList.list", null);

		assertNull(view);
		assertEquals("appointmentscheduling.AppointmentBlock.error.selectTimeSlot",
		        request.getSession().getAttribute(org.openmrs.web.WebConstants.OPENMRS_ERROR_ATTR));
	}

	@Test
	public void onSubmit_shouldRejectSlotLengthLongerThanBlock() throws Exception {
		Date start = futureStart();
		AppointmentBlock block = validBlock(new Date(start.getTime() + 60 * 60 * 1000L));
		block.setStartDate(start);
		MockHttpServletRequest request = saveRequest();

		String view = controller.onSubmit(request, new ModelMap(), block,
		        new BeanPropertyBindingResult(block, "appointmentBlock"), "61", "no",
		        "appointmentBlockList.list", null);

		assertNull(view);
		assertEquals("appointmentscheduling.AppointmentBlock.error.maximalTimeSlot",
		        request.getSession().getAttribute(org.openmrs.web.WebConstants.OPENMRS_ERROR_ATTR));
	}

	@Test
	public void onSubmit_shouldSaveBlockAndCreateSlots() throws Exception {
		Date start = futureStart();
		AppointmentBlock block = validBlock(new Date(start.getTime() + 60 * 60 * 1000L));
		block.setStartDate(start);
		MockHttpServletRequest request = saveRequest();

		String view = controller.onSubmit(request, new ModelMap(), block,
		        new BeanPropertyBindingResult(block, "appointmentBlock"), "30", "no",
		        "appointmentBlockList.list", null);

		assertEquals("redirect:appointmentBlockList.list", view);
		assertNotNull(block.getId());
		List<TimeSlot> timeSlots = appointmentService.getTimeSlotsInAppointmentBlock(block);
		assertEquals(2, timeSlots.size());
		assertEquals(block.getEndDate(), timeSlots.get(1).getEndDate());
	}

	private MockHttpServletRequest saveRequest() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("save", "Save");
		return request;
	}

	private AppointmentBlock validBlock(Date end) {
		Provider provider = Context.getProviderService().getProvider(1);
		Location location = Context.getLocationService().getLocation(3);
		AppointmentType appointmentType = appointmentService.getAppointmentType(1);
		AppointmentBlock block = new AppointmentBlock();
		block.setStartDate(futureStart());
		block.setEndDate(end);
		block.setProvider(provider);
		block.setLocation(location);
		block.setTypes(new HashSet<AppointmentType>(Arrays.asList(appointmentType)));
		return block;
	}

	private Date futureStart() {
		Calendar calendar = Calendar.getInstance();
		calendar.add(Calendar.YEAR, 5);
		calendar.set(Calendar.HOUR_OF_DAY, 10);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		return calendar.getTime();
	}
}
