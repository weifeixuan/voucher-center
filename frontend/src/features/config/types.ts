export interface Book {
  id: number;
  bookCode: string;
  bookName: string;
  targetSystem: string;
  targetSystemDesc: string;
  status: string;
}

export interface BookOption {
  code: string;
  desc: string;
}

export interface BookMetadata {
  targetSystems: BookOption[];
  books: BookOptionItem[];
}

export interface BookOptionItem {
  id: number;
  bookCode: string;
  bookName: string;
}

export interface Account {
  id: number;
  accountCode: string;
  accountName: string;
  parentCode: string | null;
  assistRequired: string | null;
}

export interface AccountRoute {
  id: number;
  routeDimCode: string;
  dimValueCode: string;
  accountCode: string;
}

export interface BookQuery {
  bookCode?: string;
  bookName?: string;
  targetSystem?: string;
  status?: string;
  page: number;
  size: number;
}

export interface AccountQuery {
  bookId: number;
  accountCode?: string;
  accountName?: string;
  page: number;
  size: number;
}

export interface RouteQuery {
  bookId: number;
  routeDimCode?: string;
  dimValueCode?: string;
  accountCode?: string;
  page: number;
  size: number;
}

export interface SaveBookInput {
  bookCode: string;
  bookName: string;
  targetSystem: string;
  status?: string;
}

export interface SaveAccountInput {
  accountCode: string;
  accountName: string;
  parentCode?: string | null;
  assistRequired?: string | null;
}

export interface SaveRouteInput {
  routeDimCode: string;
  dimValueCode: string;
  accountCode: string;
}
