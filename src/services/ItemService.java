package services;

import collections.CampusDataCache;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import exceptions.DuplicateReportException;
import exceptions.InvalidClaimException;
import exceptions.InvalidItemException;
import exceptions.StorageException;
import generics.ServiceResponse;
import models.FoundItem;
import models.LostItem;
import models.PublicFoundItemView;
import models.User;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates reporting, retrieval, updating, and deletion of Lost and Found items
 * while keeping CampusDataCache synchronized with file-backed DAOs.
 */
public class ItemService {

    private final LostItemDAO lostItemDAO;
    private final FoundItemDAO foundItemDAO;
    private final CampusDataCache cache;

    public ItemService() {
        this(new LostItemDAO(), new FoundItemDAO(), new CampusDataCache());
    }

    public ItemService(LostItemDAO lostItemDAO, FoundItemDAO foundItemDAO, CampusDataCache cache) {
        this.lostItemDAO = lostItemDAO;
        this.foundItemDAO = foundItemDAO;
        this.cache = cache;
    }

    public ServiceResponse<LostItem> reportLostItem(LostItem item)
            throws InvalidItemException, DuplicateReportException, StorageException {
        int id = lostItemDAO.insert(item);
        item.setItemId(id);
        syncCache();
        cache.recordActivity("Lost reported: " + item.getItemName() + " (#" + id + ")");
        return ServiceResponse.ok("Lost item reported successfully (#" + id + ")", item);
    }

    public ServiceResponse<FoundItem> reportFoundItem(FoundItem item)
            throws InvalidItemException, DuplicateReportException, StorageException {
        int id = foundItemDAO.insert(item);
        item.setItemId(id);
        syncCache();
        cache.recordActivity("Found reported: " + item.getItemName() + " (#" + id + ")");
        return ServiceResponse.ok("Found item reported successfully (#" + id + ")", item);
    }

    public List<LostItem> getAllLostItems() {
        List<LostItem> items = lostItemDAO.findAll();
        cache.refreshItems(items, foundItemDAO.findAll());
        return items;
    }

    public List<FoundItem> getAllFoundItems() {
        List<FoundItem> items = foundItemDAO.findAll();
        cache.refreshItems(lostItemDAO.findAll(), items);
        return items;
    }

    /**
     * Returns restricted public projections of FoundItems safe for Student browsing.
     * Excludes confidential descriptions, storage locations, security handover status, and finder IDs.
     */
    public List<PublicFoundItemView> getPublicFoundItems() {
        List<FoundItem> fullItems = foundItemDAO.findAll();
        List<PublicFoundItemView> publicViews = new ArrayList<>(fullItems.size());
        for (FoundItem item : fullItems) {
            publicViews.add(PublicFoundItemView.fromFoundItem(item));
        }
        return publicViews;
    }

    /**
     * Returns a single restricted public FoundItem view safe for Students.
     */
    public PublicFoundItemView getPublicFoundItemById(int foundId) {
        FoundItem item = foundItemDAO.findById(foundId);
        return PublicFoundItemView.fromFoundItem(item);
    }

    /**
     * Admin-only retrieval of complete FoundItem records with confidential details.
     */
    public List<FoundItem> getAllFoundItemsAuthorized(User requester)
            throws InvalidClaimException {
        requireAdmin(requester);
        return getAllFoundItems();
    }

    /**
     * Admin-only retrieval of a single complete FoundItem record.
     */
    public FoundItem getFoundByIdAuthorized(User requester, int foundId)
            throws InvalidClaimException {
        requireAdmin(requester);
        return foundItemDAO.findById(foundId);
    }

    public void requireAdmin(User requester) throws InvalidClaimException {
        if (requester == null || !requester.canVerifyClaims()) {
            throw new InvalidClaimException(
                    "Access denied: Confidential Found Item details are restricted to authorized Admins.");
        }
    }

    public List<LostItem> getLostItemsByUser(int userId) {
        return lostItemDAO.findByUserId(userId);
    }

    public List<FoundItem> getFoundItemsByUser(int userId) {
        return foundItemDAO.findByUserId(userId);
    }

    public LostItem getLostById(int lostId) {
        return lostItemDAO.findById(lostId);
    }

    public FoundItem getFoundById(int foundId) {
        return foundItemDAO.findById(foundId);
    }

    public boolean updateLostItem(LostItem item) throws InvalidItemException, StorageException {
        boolean updated = lostItemDAO.update(item);
        if (updated) {
            syncCache();
            cache.recordActivity("Updated lost item #" + item.getItemId());
        }
        return updated;
    }

    public boolean updateFoundItem(FoundItem item) throws InvalidItemException, StorageException {
        boolean updated = foundItemDAO.update(item);
        if (updated) {
            syncCache();
            cache.recordActivity("Updated found item #" + item.getItemId());
        }
        return updated;
    }

    public boolean deleteLostItem(int lostId) throws StorageException {
        boolean deleted = lostItemDAO.deleteById(lostId);
        if (deleted) {
            syncCache();
            cache.recordActivity("Deleted lost item #" + lostId);
        }
        return deleted;
    }

    public boolean deleteFoundItem(int foundId) throws StorageException {
        boolean deleted = foundItemDAO.deleteById(foundId);
        if (deleted) {
            syncCache();
            cache.recordActivity("Deleted found item #" + foundId);
        }
        return deleted;
    }

    /**
     * Admin-only deletion of a LostItem record enforced at the service layer.
     */
    public boolean deleteLostItemAuthorized(User requester, int lostId)
            throws InvalidClaimException, StorageException {
        requireAdmin(requester);
        return deleteLostItem(lostId);
    }

    /**
     * Admin-only deletion of a FoundItem record enforced at the service layer.
     */
    public boolean deleteFoundItemAuthorized(User requester, int foundId)
            throws InvalidClaimException, StorageException {
        requireAdmin(requester);
        return deleteFoundItem(foundId);
    }

    public void syncCache() {
        cache.refreshItems(lostItemDAO.findAll(), foundItemDAO.findAll());
    }

    public CampusDataCache getCache() {
        return cache;
    }
}
