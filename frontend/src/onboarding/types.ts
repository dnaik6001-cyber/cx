export type EmploymentStatus =
  | 'SALARIED'
  | 'RETIRED'
  | 'SELF_EMPLOYED'
  | 'BUSINESS_OWNER'
  | 'FREELANCE'
  | 'CONTRACT'
  | 'UNEMPLOYED'
  | 'STUDENT';

export type ExperienceLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type RiskTolerance = 'LOW' | 'MODERATE' | 'HIGH';
export type FinancialGoal = 'SAVE' | 'INVEST' | 'REDUCE_DEBT' | 'BUY_HOME' | 'RETIREMENT' | 'OTHER';
export type RiskCategory = 'CONSERVATIVE' | 'BALANCED' | 'GROWTH';
export type ExperienceCategory = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';

export interface OnboardingData {
  completed: boolean;
  countryCode: string | null;
  monthlyIncome: string | null;
  currencyCode: string | null;
  employmentStatus: EmploymentStatus | null;
  industry: string | null;
  dependentsCount: number | null;
  experienceLevel: ExperienceLevel | null;
  experienceScore: number;
  experienceCategory: ExperienceCategory | null;
  riskTolerance: RiskTolerance | null;
  toleranceScore: number;
  employmentStabilityScore: number;
  dependentsScore: number;
  riskScore: number;
  riskCategory: RiskCategory | null;
  primaryGoal: FinancialGoal | null;
  monthlySummaryEnabled: boolean | null;
}

export interface OnboardingFormValues {
  countryCode: string;
  monthlyIncome: string;
  currencyCode: string;
  employmentStatus: EmploymentStatus | '';
  industry: string;
  dependentsCount: string;
  experienceLevel: ExperienceLevel | '';
  riskTolerance: RiskTolerance | '';
  primaryGoal: FinancialGoal | '';
  monthlySummaryEnabled: boolean;
}

export function isOnboardingData(value: unknown): value is OnboardingData {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.completed === 'boolean'
    && typeof candidate.experienceScore === 'number'
    && typeof candidate.toleranceScore === 'number'
    && typeof candidate.employmentStabilityScore === 'number'
    && typeof candidate.dependentsScore === 'number'
    && typeof candidate.riskScore === 'number';
}

export function emptyOnboardingForm(): OnboardingFormValues {
  return {
    countryCode: '',
    monthlyIncome: '',
    currencyCode: '',
    employmentStatus: '',
    industry: '',
    dependentsCount: '0',
    experienceLevel: '',
    riskTolerance: '',
    primaryGoal: '',
    monthlySummaryEnabled: true,
  };
}

export function onboardingFormFromData(data: OnboardingData): OnboardingFormValues {
  return {
    countryCode: data.countryCode ?? '',
    monthlyIncome: data.monthlyIncome ?? '',
    currencyCode: data.currencyCode ?? '',
    employmentStatus: data.employmentStatus ?? '',
    industry: data.industry ?? '',
    dependentsCount: data.dependentsCount?.toString() ?? '0',
    experienceLevel: data.experienceLevel ?? '',
    riskTolerance: data.riskTolerance ?? '',
    primaryGoal: data.primaryGoal ?? '',
    monthlySummaryEnabled: data.monthlySummaryEnabled ?? true,
  };
}
