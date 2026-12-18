// Shared lookup tables used by several pages.

// Badge colour for each loan application status. Unknown statuses fall back
// to 'neutral' at the call site.
export const STATUS_BADGE = {
  DRAFT: 'neutral',
  SUBMITTED: 'info',
  IN_REVIEW: 'warning',
  UNDERWRITING_APPROVAL: 'warning',
  SANCTIONED: 'success',
  REJECTED: 'danger',
  DISBURSED: 'info',
};

// Badge colour for each credit proposal risk category.
export const RISK_BADGE = { LOW: 'success', MEDIUM: 'info', HIGH: 'warning', WATCHLIST: 'danger' };

// Loan product types (matches the backend ProductType enum).
export const PRODUCT_TYPES = ['TERM_LOAN', 'WORKING_CAPITAL_CC', 'OVERDRAFT_FACILITY', 'INVOICE_FINANCING', 'EQUIPMENT_LOAN'];

// Collateral asset types (must match collateral-service's AssetType enum).
export const ASSET_TYPES = ['PROPERTY', 'PLANT', 'MACHINERY', 'RECEIVABLES', 'GOLD', 'SECURITIES', 'FD'];
