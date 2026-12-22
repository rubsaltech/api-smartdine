package com.rubsaltech.smartdine.pos.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.order.OrderStatus;
import com.rubsaltech.smartdine.order.repository.OrderRepository;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.service.BranchService;
import com.rubsaltech.smartdine.pos.DiningArea;
import com.rubsaltech.smartdine.pos.RestaurantTable;
import com.rubsaltech.smartdine.pos.TableShape;
import com.rubsaltech.smartdine.pos.TableStatus;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.AreaRequest;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.AreaResponse;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.FloorPlanResponse;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.LayoutItem;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.LayoutRequest;
import com.rubsaltech.smartdine.pos.dto.FloorPlanDtos.TableStatusRequest;
import com.rubsaltech.smartdine.pos.dto.TableRequest;
import com.rubsaltech.smartdine.pos.dto.TableResponse;
import com.rubsaltech.smartdine.pos.repository.DiningAreaRepository;
import com.rubsaltech.smartdine.pos.repository.RestaurantTableRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BO-06: floor plan. Halls (dining areas) hold tables on a grid; the Back Office lays them out and
 * the POS shows the same room. Every placement is checked to stay inside its hall and never overlap
 * another table, so the layout the POS draws is always valid.
 */
@Service
public class FloorPlanService {

    private static final List<OrderStatus> ACTIVE_ORDER_STATUSES =
            List.of(OrderStatus.OPEN, OrderStatus.PENDING_ACCEPTANCE, OrderStatus.CONFIRMED);

    private final RestaurantTableRepository tableRepository;
    private final DiningAreaRepository areaRepository;
    private final BranchRepository branchRepository;
    private final OrderRepository orderRepository;

    public FloorPlanService(RestaurantTableRepository tableRepository, DiningAreaRepository areaRepository,
                            BranchRepository branchRepository, OrderRepository orderRepository) {
        this.tableRepository = tableRepository;
        this.areaRepository = areaRepository;
        this.branchRepository = branchRepository;
        this.orderRepository = orderRepository;
    }

    // ------------------------------------------------------------ reading

    @Transactional(readOnly = true)
    public List<RestaurantTable> listForBranch(UUID branchId) {
        return tableRepository.findAllByBranchIdAndActiveTrueOrderBySortOrderAscNameAsc(branchId);
    }

    @Transactional(readOnly = true)
    public FloorPlanResponse floorPlan(UUID branchId) {
        List<RestaurantTable> tables = listForBranch(branchId);
        Map<UUID, Long> counts = tables.stream().filter(t -> t.getArea() != null)
                .collect(Collectors.groupingBy(t -> t.getArea().getId(), Collectors.counting()));
        List<AreaResponse> areas = areaRepository.findAllByBranchIdOrderBySortOrderAscNameAsc(branchId).stream()
                .map(a -> AreaResponse.from(a, counts.getOrDefault(a.getId(), 0L).intValue()))
                .toList();
        return new FloorPlanResponse(areas, tables.stream().map(TableResponse::from).toList());
    }

    // ------------------------------------------------------------ halls

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public DiningArea createArea(UUID branchId, AreaRequest request) {
        BranchService.requireBranchScope(branchId);
        Branch branch = branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"));
        requireUniqueAreaName(branchId, request.name(), null);
        DiningArea area = new DiningArea();
        area.setBranch(branch);
        area.setName(request.name().trim());
        area.setSortOrder(request.sortOrder() != null ? request.sortOrder()
                : areaRepository.findAllByBranchIdOrderBySortOrderAscNameAsc(branchId).size());
        area.setGridWidth(request.gridWidth() != null ? request.gridWidth() : 12);
        area.setGridHeight(request.gridHeight() != null ? request.gridHeight() : 8);
        return areaRepository.save(area);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public DiningArea updateArea(UUID areaId, AreaRequest request) {
        DiningArea area = area(areaId);
        BranchService.requireBranchScope(area.getBranch().getId());
        requireUniqueAreaName(area.getBranch().getId(), request.name(), areaId);
        int width = request.gridWidth() != null ? request.gridWidth() : area.getGridWidth();
        int height = request.gridHeight() != null ? request.gridHeight() : area.getGridHeight();
        for (RestaurantTable t : tableRepository.findAllByAreaIdAndActiveTrue(areaId)) {
            if (t.getPosX() + t.getWidth() > width || t.getPosY() + t.getHeight() > height) {
                throw new ConflictException("Table " + t.getName() + " would fall outside the hall - move it first");
            }
        }
        area.setName(request.name().trim());
        if (request.sortOrder() != null) {
            area.setSortOrder(request.sortOrder());
        }
        area.setGridWidth(width);
        area.setGridHeight(height);
        return areaRepository.save(area);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void deleteArea(UUID areaId) {
        DiningArea area = area(areaId);
        BranchService.requireBranchScope(area.getBranch().getId());
        int tables = tableRepository.findAllByAreaIdAndActiveTrue(areaId).size();
        if (tables > 0) {
            throw new ConflictException("'" + area.getName() + "' still has " + tables
                    + " table(s) - move or remove them first");
        }
        // inactive (removed) tables may still point here for history; detach them
        tableRepository.findAllByBranchId(area.getBranch().getId()).stream()
                .filter(t -> t.getArea() != null && t.getArea().getId().equals(areaId))
                .forEach(t -> t.setArea(null));
        areaRepository.delete(area);
    }

    // ------------------------------------------------------------ tables

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public RestaurantTable createTable(UUID branchId, TableRequest request) {
        BranchService.requireBranchScope(branchId);
        Branch branch = branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"));
        requireUniqueTableName(branchId, request.name(), null);

        RestaurantTable table = new RestaurantTable();
        table.setBranch(branch);
        table.setName(request.name().trim());
        table.setSeats(request.seats());
        table.setSortOrder(tableRepository.findAllByBranchIdAndActiveTrueOrderBySortOrderAscNameAsc(branchId).size());
        applyShape(table, request.shape(), request.width(), request.height());

        DiningArea area = resolveAreaForNewTable(branchId, request.areaId());
        table.setArea(area);
        if (request.posX() != null && request.posY() != null) {
            table.setPosX(request.posX());
            table.setPosY(request.posY());
            requirePlacement(table, area, tableRepository.findAllByAreaIdAndActiveTrue(area.getId()));
        } else {
            autoPlace(table, area);
        }
        return tableRepository.save(table);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public RestaurantTable updateTable(UUID tableId, TableRequest request) {
        RestaurantTable table = activeTable(tableId);
        UUID branchId = table.getBranch().getId();
        BranchService.requireBranchScope(branchId);
        requireUniqueTableName(branchId, request.name(), tableId);
        table.setName(request.name().trim());
        table.setSeats(request.seats());
        applyShape(table, request.shape() != null ? request.shape() : table.getShape(),
                request.width() != null ? request.width() : table.getWidth(),
                request.height() != null ? request.height() : table.getHeight());

        DiningArea area = request.areaId() != null ? area(request.areaId()) : table.getArea();
        if (area != null && !area.getBranch().getId().equals(branchId)) {
            throw new BadRequestException("That hall belongs to another branch");
        }
        boolean moved = area != null && (table.getArea() == null || !table.getArea().getId().equals(area.getId()));
        table.setArea(area);
        if (request.posX() != null && request.posY() != null) {
            table.setPosX(request.posX());
            table.setPosY(request.posY());
        } else if (moved) {
            autoPlace(table, area);
        }
        if (area != null) {
            requirePlacement(table, area, tableRepository.findAllByAreaIdAndActiveTrue(area.getId()));
        }
        return tableRepository.save(table);
    }

    /** Removes a table from the floor plan. It stays in the database because old orders reference it. */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public void deleteTable(UUID tableId) {
        RestaurantTable table = activeTable(tableId);
        BranchService.requireBranchScope(table.getBranch().getId());
        if (orderRepository.existsByTableIdAndStatusIn(tableId, ACTIVE_ORDER_STATUSES)) {
            throw new ConflictException("Table " + table.getName() + " has an open order - settle it first");
        }
        table.setActive(false);
        tableRepository.save(table);
    }

    /** Saves the editor's final positions for many tables at once, validating the end state as a whole. */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public List<RestaurantTable> saveLayout(UUID branchId, LayoutRequest request) {
        BranchService.requireBranchScope(branchId);
        Map<UUID, RestaurantTable> byId = new HashMap<>();
        for (RestaurantTable t : listForBranch(branchId)) {
            byId.put(t.getId(), t);
        }
        Map<UUID, DiningArea> areas = areaRepository.findAllByBranchIdOrderBySortOrderAscNameAsc(branchId).stream()
                .collect(Collectors.toMap(DiningArea::getId, a -> a));

        for (LayoutItem item : request.tables()) {
            RestaurantTable t = byId.get(item.id());
            if (t == null) {
                throw new NotFoundException("Table not found on this branch's floor plan");
            }
            DiningArea area = null;
            if (item.areaId() != null) {
                area = areas.get(item.areaId());
                if (area == null) {
                    throw new BadRequestException("Hall not found on this branch");
                }
            }
            t.setArea(area);
            t.setPosX(item.posX());
            t.setPosY(item.posY());
            applyShape(t, item.shape() != null ? item.shape() : t.getShape(), item.width(), item.height());
        }

        // validate the final arrangement hall by hall
        Map<UUID, List<RestaurantTable>> byArea = byId.values().stream().filter(t -> t.getArea() != null)
                .collect(Collectors.groupingBy(t -> t.getArea().getId()));
        for (Map.Entry<UUID, List<RestaurantTable>> e : byArea.entrySet()) {
            for (RestaurantTable t : e.getValue()) {
                requirePlacement(t, areas.get(e.getKey()), e.getValue());
            }
        }
        return tableRepository.saveAll(byId.values());
    }

    /** POS: reserve a table (optionally with a note) or free it again. */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','CASHIER_WAITER')")
    @Transactional
    public RestaurantTable updateStatus(UUID tableId, TableStatusRequest request) {
        RestaurantTable table = activeTable(tableId);
        BranchService.requireBranchScope(table.getBranch().getId());
        if (request.status() == TableStatus.OCCUPIED) {
            throw new BadRequestException("A table becomes occupied by opening an order on it");
        }
        table.setStatus(request.status());
        table.setReservationNote(request.status() == TableStatus.RESERVED && request.reservationNote() != null
                && !request.reservationNote().isBlank() ? request.reservationNote().trim() : null);
        return tableRepository.save(table);
    }

    // ------------------------------------------------------------ helpers

    private DiningArea resolveAreaForNewTable(UUID branchId, UUID areaId) {
        if (areaId != null) {
            DiningArea area = area(areaId);
            if (!area.getBranch().getId().equals(branchId)) {
                throw new BadRequestException("That hall belongs to another branch");
            }
            return area;
        }
        // no hall given (e.g. older clients): use the first hall, creating "Main Hall" if there is none
        return areaRepository.findAllByBranchIdOrderBySortOrderAscNameAsc(branchId).stream().findFirst()
                .orElseGet(() -> createArea(branchId, new AreaRequest("Main Hall", 0, 12, 8)));
    }

    private static void applyShape(RestaurantTable t, TableShape shape, Integer width, Integer height) {
        TableShape s = shape != null ? shape : TableShape.SQUARE;
        int w = width != null ? width : (s == TableShape.RECTANGLE ? 3 : 2);
        int h = height != null ? height : 2;
        if (s != TableShape.RECTANGLE && w != h) {
            int side = Math.max(w, h); // square and round tables are as wide as they are deep
            w = side;
            h = side;
        }
        t.setShape(s);
        t.setWidth(w);
        t.setHeight(h);
    }

    /** First free spot scanning row by row; grows the hall downwards if it is full. */
    private void autoPlace(RestaurantTable table, DiningArea area) {
        List<RestaurantTable> others = tableRepository.findAllByAreaIdAndActiveTrue(area.getId()).stream()
                .filter(o -> !Objects.equals(o.getId(), table.getId())).toList();
        for (int y = 0; ; y++) {
            if (y + table.getHeight() > area.getGridHeight()) {
                if (area.getGridHeight() + table.getHeight() > 40) {
                    throw new ConflictException("Hall '" + area.getName() + "' is full - enlarge it or use another hall");
                }
                area.setGridHeight(area.getGridHeight() + table.getHeight());
                areaRepository.save(area);
            }
            for (int x = 0; x + table.getWidth() <= area.getGridWidth(); x++) {
                table.setPosX(x);
                table.setPosY(y);
                if (others.stream().noneMatch(o -> overlaps(table, o))) {
                    return;
                }
            }
        }
    }

    private static void requirePlacement(RestaurantTable t, DiningArea area, List<RestaurantTable> sameArea) {
        if (t.getPosX() + t.getWidth() > area.getGridWidth() || t.getPosY() + t.getHeight() > area.getGridHeight()) {
            throw new BadRequestException("Table " + t.getName() + " does not fit inside '" + area.getName() + "'");
        }
        for (RestaurantTable o : sameArea) {
            if (!Objects.equals(o.getId(), t.getId()) && overlaps(t, o)) {
                throw new BadRequestException("Tables " + t.getName() + " and " + o.getName() + " overlap");
            }
        }
    }

    static boolean overlaps(RestaurantTable a, RestaurantTable b) {
        return a.getPosX() < b.getPosX() + b.getWidth() && b.getPosX() < a.getPosX() + a.getWidth()
                && a.getPosY() < b.getPosY() + b.getHeight() && b.getPosY() < a.getPosY() + a.getHeight();
    }

    private void requireUniqueTableName(UUID branchId, String name, UUID exceptId) {
        boolean taken = listForBranch(branchId).stream()
                .anyMatch(t -> !t.getId().equals(exceptId) && t.getName().equalsIgnoreCase(name.trim()));
        if (taken) {
            throw new ConflictException("A table named '" + name.trim() + "' already exists");
        }
    }

    private void requireUniqueAreaName(UUID branchId, String name, UUID exceptId) {
        boolean taken = areaRepository.findAllByBranchIdOrderBySortOrderAscNameAsc(branchId).stream()
                .anyMatch(a -> !a.getId().equals(exceptId) && a.getName().equalsIgnoreCase(name.trim()));
        if (taken) {
            throw new ConflictException("A hall named '" + name.trim() + "' already exists");
        }
    }

    private DiningArea area(UUID id) {
        return areaRepository.findById(id).orElseThrow(() -> new NotFoundException("Hall not found"));
    }

    private RestaurantTable activeTable(UUID id) {
        RestaurantTable t = tableRepository.findById(id).orElseThrow(() -> new NotFoundException("Table not found"));
        if (!t.isActive()) {
            throw new NotFoundException("Table not found");
        }
        return t;
    }
}
