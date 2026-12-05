import { IconType } from "react-icons/lib";

export interface INavProps {
  name: string;
  path: string;
  icon: IconType;
}

export interface IUploadedFile {
  fileName?: string;
  fileUrl?: string;
  uploadDate?: string;
}

export interface IPropertyData {
  id?: number;
  title?: string;
  buyerLastName?: string;
  buyerFirstName?: string;
  buyerAddress?: string;
  sellerLastName?: string;
  sellerFirstName?: string;
  sellerAddress?: string;
  propertyAddress?: string;
  city?: string;
  lgaOrProvince?: string;
  state?: string;
  country?: string;
  closestLandmark?: string;
  uploadedBy?: string;
  uploaderName?: string;
  uploaderAddress?: string;
  uploaderEmail?: string;
  uploaderPhone?: string;
  relationshipToParties?: string;
  consentLetterUrl: string;
  userId?: number;
  documents: IPropertyDocument[];
  propertyType?: string;
  approvalStatus?: ApprovalStatus;
  rejectionReason?: string;
  mainPropertyImageUrl?: string;
  propertyImageUrl1?: string;
  propertyImageUrl2?: string;
  documentsToResubmit?: string[];
  cost?: string;
  transactionDate?: string;
  propertyTitle?: string;
}

export interface IPropertyDataDefault {
  id: number;
  title: string;
  city: string;
  state: string;
  country: string;
  lgaOrProvince: string;
  hasCertificateOfOccupancy: boolean;
}

export interface IPropertyDocument {
  documentType?: string;
  documentUrl?: string;
  propertyAssetId?: number;
  id?: number;
  formats?: string;
}

export type ApprovalStatus =
  | "APPROVED"
  | "REJECTED"
  | "PENDING"
  | "RESUBMISSION_REQUESTED"
  | "RESUBMITTED";

export interface Coordinate {
  latitude?: number;
  longitude?: number;
  lat?: number;
  lng?: number;
}

export interface CountryCurrency {
  currency: string;
  abbreviation: string;
  symbol: string;
}

export interface User {
  id?: number;
  fullName?: string;
  phone?: string;
  email?: string;
  registrationStatus?: "STEP_1" | "STEP_2" | "STEP_3" | "COMPLETED" | null;
  addressLine1?: string;
  addressLine2?: string;
  city?: string;
  state?: string;
  country?: string;
}
