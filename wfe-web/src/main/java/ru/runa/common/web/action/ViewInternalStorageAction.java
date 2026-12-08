package ru.runa.common.web.action;

import com.google.common.base.Strings;
import com.google.common.io.Files;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.io.FilenameUtils;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;
import ru.runa.common.web.HTMLUtils;
import ru.runa.common.web.Resources;
import ru.runa.common.web.form.ViewInternalStorageForm;
import ru.runa.wfe.InternalApplicationException;
import ru.runa.wfe.datasource.DataSource;
import ru.runa.wfe.datasource.DataSourceStorage;
import ru.runa.wfe.datasource.DataSourceStuff;
import ru.runa.wfe.datasource.ExcelDataSource;
import ru.runa.wfe.var.logic.InternalStorageReferenceService;

/**
 * @struts:action path="/viewInternalStorage" name="viewInternalStorageForm" validate="false"
 * @struts.action-forward name="success" path="/displayInternalStorage.do" redirect = "false"
 */
public class ViewInternalStorageAction extends ActionBase {

    public static final String ACTION_PATH = "/viewInternalStorage";

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm actionForm, HttpServletRequest request, HttpServletResponse response) {
        try {
            ViewInternalStorageForm form = (ViewInternalStorageForm) actionForm;
            String workbookPath = null;
            DataSource ds = DataSourceStorage.getDataSource(DataSourceStuff.INTERNAL_STORAGE_DATA_SOURCE_NAME);
            if (ds instanceof ExcelDataSource) {
                ExcelDataSource eds = (ExcelDataSource) ds;
                workbookPath = eds.getFilePath();
                request.setAttribute("workbookPath", workbookPath);
                if (form.getMode() == ViewInternalStorageForm.MODE_DOWNLOAD) {
                    String encodedFileName = HTMLUtils.encodeFileName(request, form.getWorkbookName());
                    response.setHeader("Content-disposition", "attachment; filename=\"" + encodedFileName + "\"");
                    OutputStream os = response.getOutputStream();
                    Files.copy(new File(form.getWorkbookPath() + "/" + form.getWorkbookName()), os);
                    os.flush();
                    return null;
                }
            } else {
                throw new InternalApplicationException("Excel internal storage allowed only");
            }
            form.setWorkbookPath(workbookPath);
            String workbookName = form.getWorkbookName();
            if (!Strings.isNullOrEmpty(workbookPath) && !Strings.isNullOrEmpty(workbookName)) {
                try (InputStream is = new FileInputStream(workbookPath + "/" + workbookName)) {
                    Workbook wb;
                    if (workbookName.endsWith(".xls")) {
                        wb = new HSSFWorkbook(is);
                    } else if (workbookName.endsWith(".xlsx")) {
                        wb = new XSSFWorkbook(is);
                    } else {
                        throw new IllegalArgumentException("excel file extension is incorrect");
                    }
                    Sheet sheet = wb.getSheet(resolveSheetName(workbookName));
                    List<List<Cell>> data = new ArrayList<>();
                    int columnNumber = getSheetContent(sheet, data);
                    StringBuffer sheetContent = new StringBuffer();
                    if (columnNumber > 0 && data.size() > 0) {
                        sheetContent.append("<table class=\"list\">");
                        for (List<Cell> row : data) {
                            sheetContent.append("<tr class>");
                            for (Cell cell : row) {
                                sheetContent.append("<td class=\"list\">");
                                sheetContent.append(cellValue(cell));
                                sheetContent.append("</td>");
                            }
                            sheetContent.append("</tr>");
                        }
                        sheetContent.append("</table>");
                    }
                    request.setAttribute("workbookContent", sheetContent.toString());
                    wb.close();
                }
            }
            return mapping.findForward(Resources.FORWARD_SUCCESS);
        } catch (Exception e) {
            addError(request, e);
            return mapping.findForward(Resources.FORWARD_FAILURE);
        }
    }

    private Object cellValue(Cell cell) {
        if (cell == null) {
            return "";
        }
        Object value;
        switch (cell.getCellType()) {
            case STRING:
                value = cell.getRichStringCellValue().getString();
                break;
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    value = cell.getDateCellValue();
                } else {
                    value = cell.getNumericCellValue();
                }
                break;
            case BOOLEAN:
                value = cell.getBooleanCellValue();
                break;
            case FORMULA:
                value = cell.getCellFormula();
                break;
            default:
                value = cell.getStringCellValue();
        }
        return value;
    }

    private static String resolveSheetName(String workbookName) {
        String name = FilenameUtils.removeExtension(workbookName);
        if (name.endsWith(InternalStorageReferenceService.BY_REFERENCE_FILE_SUFFIX)) {
            name = name.substring(0, name.length() - InternalStorageReferenceService.BY_REFERENCE_FILE_SUFFIX.length());
        }
        return name;
    }

    private int getSheetContent(Sheet sheet, List<List<Cell>> data) {
        if (sheet == null) {
            return 0;
        }
        int columnNumber = 0;
        for (int r = 0; r <= sheet.getLastRowNum(); r++) {
            List<Cell> cells = new ArrayList<>();
            Row row = sheet.getRow(r);
            if (row == null) {
                break;
            } else {
                for (int c = 0; c < row.getLastCellNum(); c++) {
                    cells.add(row.getCell(c));
                }
            }
            data.add(cells);
            columnNumber = Math.max(columnNumber, cells.size());
        }
        return columnNumber;
    }

}
