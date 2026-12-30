import { IsEnum, IsOptional, IsString } from 'class-validator';
import { CallType } from '../../firebase/firestore-types';

export class InitiateCallDto {
  @IsOptional()
  @IsString()
  receiverId?: string;

  @IsOptional()
  @IsString()
  conversationId?: string;

  @IsEnum(CallType)
  type: CallType = CallType.AUDIO;
}

export class JoinCallDto {
  @IsString()
  callId!: string;
}

export class EndCallDto {
  @IsString()
  callId!: string;
}

export class IceServerResponseDto {
  @IsString()
  urls!: string | string[];

  @IsOptional()
  @IsString()
  username?: string;

  @IsOptional()
  @IsString()
  credential?: string;
}
